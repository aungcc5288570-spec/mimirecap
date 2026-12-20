package com.example.ui.components

import android.media.MediaPlayer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MicVoiceSampleRecorder
import com.example.data.NaraVoiceDownloadState
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.ElevenLabsModelOption
import com.example.model.GeminiTtsModelOption
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.NeuralVoicePresets
import com.example.model.TtsPlaybackState
import com.example.model.VoiceCloneUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleAccent500
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralVoiceQuickBar(
    config: NeuralVoiceConfig,
    selectedProfile: BurmeseVoiceProfile,
    onSelectEngine: (NeuralVoiceEngineType) -> Unit,
    onSelectAzureVoice: (String) -> Unit,
    onSelectElevenLabsVoice: (String) -> Unit,
    onSelectFishReferenceId: (String) -> Unit,
    onSelectOpenAiVoice: (String) -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onSelectEdgeVoice: (String) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    isPreviewSpeaking: Boolean = false,
    isPreviewLoading: Boolean = false,
    onPreviewVoice: () -> Unit = {},
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onCancelNaraDownload: (String) -> Unit = {},
) {
    Surface(
        color = Obsidian900,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("neural_voice_quick_bar"),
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
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.nv_engine_selector_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Surface(
                    color = if (config.isEngineReady(config.engine)) EmeraldTintDark else GoldTintDark,
                    shape = CircleShape,
                ) {
                    Text(
                        text = config.activeVoiceLabel(selectedProfile),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (config.isEngineReady(config.engine)) EmeraldSuccessDark else Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            val selectableEngines = remember(config) {
                NeuralVoicePresets.selectableEnginesFor(config)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                selectableEngines.forEach { engine ->
                    val selected = config.engine == engine
                    val ready = config.isEngineReady(engine)
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (selected) 1.3.dp else 1.dp,
                            color = if (selected) Gold400 else PurpleBorder,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectEngine(engine) }
                            .testTag("nv_engine_chip_${engine.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = engine.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Gold300 else PureWhite,
                            )
                            Text(
                                text = when {
                                    engine == NeuralVoiceEngineType.DEVICE_TTS ||
                                        engine == NeuralVoiceEngineType.EDGE_TTS ||
                                        ready -> engine.badge
                                    engine == NeuralVoiceEngineType.NARA_MINI -> stringResource(R.string.nv_nara_badge_not_downloaded)
                                    else -> stringResource(R.string.nv_free_fallback_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    engine == NeuralVoiceEngineType.DEVICE_TTS -> Slate400
                                    ready -> EmeraldSuccessDark
                                    else -> Gold300
                                },
                            )
                        }
                    }
                }
            }

            if (config.engine != NeuralVoiceEngineType.DEVICE_TTS) {
                val activeId = config.effectiveVoiceId(selectedProfile)
                val presets = remember(config.engine) {
                    NeuralVoicePresets.uiSelectablePresetsFor(config.engine)
                }
                val burmesePresets = remember(presets) { presets.filter { it.isBurmeseNative } }
                val activePresets = remember(presets, burmesePresets) { burmesePresets.ifEmpty { presets } }
                val malePresets = remember(activePresets) { activePresets.filter { !it.isFemale } }
                val femalePresets = remember(activePresets) { activePresets.filter { it.isFemale } }
                val clonedForEngine = remember(config.engine, config.clonedVoices) {
                    config.clonedVoices.filter { clone -> clone.provider == config.engine }
                }

                // Unlocked All-Voices Indicator Pill (no padlock lock)
                Surface(
                    color = EmeraldTintDark.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nv_gender_lock_badge"),
                ) {
                    Text(
                        text = stringResource(R.string.nv_all_voices_unlocked_hint),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                if (clonedForEngine.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        clonedForEngine.forEach { clone ->
                            val cloneActiveId = when (config.engine) {
                                NeuralVoiceEngineType.EDGE_TTS -> config.edgeVoiceName
                                NeuralVoiceEngineType.ELEVENLABS -> config.elevenLabsVoiceId
                                NeuralVoiceEngineType.FISH_AUDIO -> config.fishReferenceId
                                else -> ""
                            }
                            val selected = cloneActiveId == clone.voiceId
                            Surface(
                                color = if (selected) PurpleTintDark else Obsidian950,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleAccent400),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        val clonePreset = NeuralVoicePreset(
                                            id = "clone_${clone.voiceId}",
                                            engine = clone.provider,
                                            label = clone.name,
                                            subtitle = "",
                                            isFemale = NeuralVoicePresets.isFemaleVoice(clone.provider, clone.voiceId),
                                            voiceIdOrName = clone.voiceId,
                                            isBurmeseNative = true,
                                        )
                                        if (onSelectPresetAndPreview != null) {
                                            onSelectPresetAndPreview(clonePreset)
                                        } else {
                                            when (config.engine) {
                                                NeuralVoiceEngineType.EDGE_TTS -> onSelectEdgeVoice(clone.voiceId)
                                                NeuralVoiceEngineType.ELEVENLABS -> onSelectElevenLabsVoice(clone.voiceId)
                                                NeuralVoiceEngineType.FISH_AUDIO -> onSelectFishReferenceId(clone.voiceId)
                                                else -> Unit
                                            }
                                        }
                                    }
                                    .testTag("nv_clone_chip_${clone.voiceId}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (clone.provider == NeuralVoiceEngineType.EDGE_TTS) {
                                            "${clone.name} (Free Clone)"
                                        } else {
                                            "${clone.name} (Clone)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Gold300 else PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }

                if (malePresets.isNotEmpty()) {
                    Text(
                        text = if (burmesePresets.isNotEmpty()) {
                            stringResource(R.string.nv_burmese_male_voices_header)
                        } else {
                            "♂ Male Voices"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        malePresets.forEach { preset ->
                            val selected = activeId == preset.voiceIdOrName
                            Surface(
                                color = if (selected) PurpleTintDark else Obsidian950,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (onSelectPresetAndPreview != null) {
                                            onSelectPresetAndPreview(preset)
                                        } else {
                                            when (config.engine) {
                                                NeuralVoiceEngineType.EDGE_TTS -> onSelectEdgeVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.GEMINI_TTS -> onSelectGeminiVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.AZURE_NEURAL_MM -> onSelectAzureVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.ELEVENLABS -> onSelectElevenLabsVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.FISH_AUDIO -> onSelectFishReferenceId(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.OPENAI_TTS -> onSelectOpenAiVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.NARA_MINI -> onSelectNaraVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.DEVICE_TTS -> Unit
                                            }
                                        }
                                    }
                                    .testTag("nv_preset_chip_${preset.id}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) PureWhite else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                if (femalePresets.isNotEmpty()) {
                    Text(
                        text = if (burmesePresets.isNotEmpty()) {
                            stringResource(R.string.nv_burmese_female_voices_header)
                        } else {
                            "♀ Female Voices"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PurpleAccent300,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        femalePresets.forEach { preset ->
                            val selected = activeId == preset.voiceIdOrName
                            Surface(
                                color = if (selected) PurpleTintDark else Obsidian950,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (onSelectPresetAndPreview != null) {
                                            onSelectPresetAndPreview(preset)
                                        } else {
                                            when (config.engine) {
                                                NeuralVoiceEngineType.EDGE_TTS -> onSelectEdgeVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.GEMINI_TTS -> onSelectGeminiVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.AZURE_NEURAL_MM -> onSelectAzureVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.ELEVENLABS -> onSelectElevenLabsVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.FISH_AUDIO -> onSelectFishReferenceId(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.OPENAI_TTS -> onSelectOpenAiVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.NARA_MINI -> onSelectNaraVoice(preset.voiceIdOrName)
                                                NeuralVoiceEngineType.DEVICE_TTS -> Unit
                                            }
                                        }
                                    }
                                    .testTag("nv_preset_chip_${preset.id}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) PureWhite else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                if (config.engine == NeuralVoiceEngineType.NARA_MINI && !config.isNaraVoiceReady(activeId)) {
                    NaraMiniInlineDownloadBanner(
                        activeVoiceId = activeId,
                        downloadState = naraDownloadStates[activeId],
                        onDownloadVoice = onDownloadNaraVoice,
                        onCancelDownload = onCancelNaraDownload,
                    )
                } else if (!config.isEngineReady(config.engine)) {
                    Surface(
                        color = GoldTintDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.nv_free_fallback_banner, config.engine.displayName),
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onOpenVoiceSettings,
                                modifier = Modifier.testTag("nv_open_voice_keys_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.nv_open_voice_keys_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold400,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPreviewVoice,
                border = BorderStroke(
                    1.dp,
                    when {
                        isPreviewLoading -> Gold400
                        isPreviewSpeaking -> CrimsonErrorDark
                        else -> Gold400.copy(alpha = 0.65f)
                    },
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("nv_quick_preview_button"),
            ) {
                if (isPreviewLoading) {
                    CircularProgressIndicator(
                        color = Gold400,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (isPreviewSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isPreviewSpeaking) CrimsonErrorDark else Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isPreviewLoading -> stringResource(R.string.tts_generating_audio_spinner)
                        isPreviewSpeaking -> stringResource(R.string.nv_preview_stop_btn)
                        else -> stringResource(R.string.nv_preview_btn)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isPreviewSpeaking && !isPreviewLoading) CrimsonErrorDark else Gold300,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreRecapVoicePreviewCard(
    config: NeuralVoiceConfig,
    selectedProfile: BurmeseVoiceProfile,
    ttsState: TtsPlaybackState,
    speechRate: Float,
    enabled: Boolean,
    onSelectVoiceProfile: (BurmeseVoiceProfile) -> Unit,
    onSelectEngine: (NeuralVoiceEngineType) -> Unit,
    onSelectGeminiModel: (GeminiTtsModelOption) -> Unit,
    onSelectGeminiVoice: (String) -> Unit,
    onSelectAzureVoice: (String) -> Unit,
    onSelectElevenLabsVoice: (String) -> Unit,
    onSelectFishReferenceId: (String) -> Unit,
    onSelectOpenAiVoice: (String) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onPreviewSample: (String, NeuralVoicePreset?) -> Unit,
    onStopPreview: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onSelectEdgeVoice: (String) -> Unit = {},
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onCancelNaraDownload: (String) -> Unit = {},
) {
    val defaultSample = stringResource(R.string.nv_preview_default_sample)
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sampleDraft by rememberSaveable { mutableStateOf(defaultSample) }
    val isSpeaking = ttsState.isSpeaking
    val isLoading = ttsState.isLoading

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (expanded) Gold400.copy(alpha = 0.6f) else PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pre_recap_voice_preview_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.prerecap_voice_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = "${config.engine.displayName} • ${config.activeVoiceLabel(selectedProfile)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.isEngineReady(config.engine)) EmeraldSuccessDark else Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        color = if (isSpeaking && !isLoading) CrimsonTintDark else GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (isSpeaking && !isLoading) CrimsonErrorDark else Gold400),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = enabled) {
                                if (isSpeaking || isLoading) {
                                    onStopPreview()
                                } else {
                                    onPreviewSample(sampleDraft, null)
                                }
                            }
                            .testTag("prerecap_quick_play_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Gold400,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .testTag("prerecap_quick_play_spinner"),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isSpeaking) R.string.nv_preview_stop_btn else R.string.nv_preview_btn
                                    ),
                                    tint = if (isSpeaking) CrimsonErrorDark else Gold300,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = when {
                                    isLoading -> "Loading"
                                    isSpeaking -> "Stop"
                                    else -> "Listen"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSpeaking && !isLoading) CrimsonErrorDark else Gold300,
                            )
                        }
                    }

                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = Slate400,
                        )
                    }
                }
            }

            if (!ttsState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonTintDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prerecap_tts_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonErrorDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = ttsState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonErrorDark,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.prerecap_voice_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )

                    // Base Burmese Voice Gender / Profile (Thiha vs Nila)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            BurmeseVoiceProfile.THIHA to stringResource(R.string.voice_thiha_name),
                            BurmeseVoiceProfile.NILA to stringResource(R.string.voice_nila_name),
                        ).forEach { (profile, label) ->
                            val picked = selectedProfile == profile
                            Surface(
                                color = if (picked) PurpleTintDark else PurpleCardSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (picked) PurpleAccent400 else PurpleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = enabled) { onSelectVoiceProfile(profile) },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) PureWhite else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }

                    // Engine Selector Chips (only working ready voices shown)
                    val preRecapEngines = remember(config) {
                        NeuralVoicePresets.selectableEnginesFor(config)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        preRecapEngines.forEach { engine ->
                            val selected = config.engine == engine
                            val ready = config.isEngineReady(engine)
                            Surface(
                                color = if (selected) GoldTintDark else PurpleCardSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.3.dp else 1.dp,
                                    color = if (selected) Gold400 else PurpleBorder,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = enabled) { onSelectEngine(engine) }
                                    .testTag("prerecap_engine_${engine.name}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    Text(
                                        text = engine.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Gold300 else PureWhite,
                                    )
                                    Text(
                                        text = when {
                                            engine == NeuralVoiceEngineType.DEVICE_TTS ||
                                                engine == NeuralVoiceEngineType.EDGE_TTS ||
                                                ready -> engine.badge
                                            engine == NeuralVoiceEngineType.NARA_MINI -> stringResource(R.string.nv_nara_badge_not_downloaded)
                                            else -> stringResource(R.string.nv_free_fallback_badge)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            engine == NeuralVoiceEngineType.DEVICE_TTS -> Slate400
                                            ready -> EmeraldSuccessDark
                                            else -> Gold300
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Gemini TTS Model toggle when Gemini Native AI is active
                    if (config.engine == NeuralVoiceEngineType.GEMINI_TTS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GeminiTtsModelOption.entries.forEach { option ->
                                val picked = config.geminiTtsModel == option
                                Surface(
                                    color = if (picked) GoldTintDark else PurpleCardElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (picked) Gold400 else PurpleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = enabled) { onSelectGeminiModel(option) },
                                ) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (picked) Gold300 else Slate200,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Voice Character Presets (All Male, Female, & Cloned Voices unlocked — tap selects + previews immediately!)
                    if (config.engine != NeuralVoiceEngineType.DEVICE_TTS) {
                        val currentId = config.effectiveVoiceId(selectedProfile)
                        val presets = remember(config.engine) {
                            NeuralVoicePresets.uiSelectablePresetsFor(config.engine)
                        }
                        val burmesePresets = remember(presets) { presets.filter { it.isBurmeseNative } }
                        val activePresets = remember(presets, burmesePresets) { burmesePresets.ifEmpty { presets } }
                        val malePresets = remember(activePresets) { activePresets.filter { !it.isFemale } }
                        val femalePresets = remember(activePresets) { activePresets.filter { it.isFemale } }
                        val clonedForEngine = remember(config.engine, config.clonedVoices) {
                            config.clonedVoices.filter { clone -> clone.provider == config.engine }
                        }

                        Surface(
                            color = EmeraldTintDark.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.nv_all_voices_unlocked_hint),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }

                        if (clonedForEngine.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                clonedForEngine.forEach { clone ->
                                    val cloneActiveId = when (config.engine) {
                                        NeuralVoiceEngineType.EDGE_TTS -> config.edgeVoiceName
                                        NeuralVoiceEngineType.ELEVENLABS -> config.elevenLabsVoiceId
                                        NeuralVoiceEngineType.FISH_AUDIO -> config.fishReferenceId
                                        else -> ""
                                    }
                                    val picked = cloneActiveId == clone.voiceId
                                    val cloneIsFemale = NeuralVoicePresets.isFemaleVoice(clone.provider, clone.voiceId)
                                    Surface(
                                        color = if (picked) PurpleTintDark else PurpleCardElevated,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (picked) Gold400 else PurpleAccent400),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = enabled) {
                                                onPreviewSample(
                                                    sampleDraft,
                                                    NeuralVoicePreset(
                                                        id = "clone_${clone.voiceId}",
                                                        engine = clone.provider,
                                                        label = clone.name,
                                                        subtitle = "",
                                                        isFemale = cloneIsFemale,
                                                        voiceIdOrName = clone.voiceId,
                                                        isBurmeseNative = true,
                                                    ),
                                                )
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Gold400,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = if (clone.provider == NeuralVoiceEngineType.EDGE_TTS) {
                                                    "${clone.name} (Free Clone)"
                                                } else {
                                                    "${clone.name} (Clone)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (picked) Gold300 else PureWhite,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (malePresets.isNotEmpty()) {
                            Text(
                                text = if (burmesePresets.isNotEmpty()) {
                                    stringResource(R.string.nv_burmese_male_voices_header)
                                } else {
                                    "♂ Male Voices"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                malePresets.forEach { preset ->
                                    val picked = currentId == preset.voiceIdOrName
                                    Surface(
                                        color = if (picked) PurpleTintDark else PurpleCardElevated,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (picked) Gold400 else PurpleBorder),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = enabled) {
                                                onPreviewSample(sampleDraft, preset)
                                            }
                                            .testTag("prerecap_preset_${preset.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = if (picked) Gold400 else PurpleAccent300,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                color = if (picked) PureWhite else Slate200,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (femalePresets.isNotEmpty()) {
                            Text(
                                text = if (burmesePresets.isNotEmpty()) {
                                    stringResource(R.string.nv_burmese_female_voices_header)
                                } else {
                                    "♀ Female Voices"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                femalePresets.forEach { preset ->
                                    val picked = currentId == preset.voiceIdOrName
                                    Surface(
                                        color = if (picked) PurpleTintDark else PurpleCardElevated,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (picked) Gold400 else PurpleBorder),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .minimumInteractiveComponentSize()
                                            .clickable(enabled = enabled) {
                                                onPreviewSample(sampleDraft, preset)
                                            }
                                            .testTag("prerecap_preset_${preset.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = if (picked) Gold400 else PurpleAccent300,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                color = if (picked) PureWhite else Slate200,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (config.engine == NeuralVoiceEngineType.NARA_MINI && !config.isNaraVoiceReady(currentId)) {
                            NaraMiniInlineDownloadBanner(
                                activeVoiceId = currentId,
                                downloadState = naraDownloadStates[currentId],
                                onDownloadVoice = onDownloadNaraVoice,
                                onCancelDownload = onCancelNaraDownload,
                            )
                        } else if (!config.isEngineReady(config.engine)) {
                            Surface(
                                color = GoldTintDark,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.nv_free_fallback_banner, config.engine.displayName),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Gold300,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onOpenVoiceSettings) {
                                        Text(
                                            text = stringResource(R.string.nv_open_voice_keys_btn),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold400,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Speed Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = String.format(Locale.US, stringResource(R.string.prerecap_voice_speed_label), speechRate),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                        listOf(0.85f, 1.0f, 1.15f, 1.30f).forEach { rateOpt ->
                            val picked = kotlin.math.abs(speechRate - rateOpt) < 0.04f
                            Surface(
                                color = if (picked) GoldTintDark else PurpleCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (picked) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = enabled) { onSpeechRateChange(rateOpt) },
                            ) {
                                Text(
                                    text = "${rateOpt}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) Gold300 else Slate200,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Sample Burmese Sentence + Listen Button
                    OutlinedTextField(
                        value = sampleDraft,
                        onValueChange = { sampleDraft = it },
                        enabled = enabled,
                        minLines = 2,
                        maxLines = 3,
                        label = {
                            Text(
                                text = stringResource(R.string.prerecap_voice_sample_label),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            cursorColor = Gold400,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prerecap_voice_sample_input"),
                    )

                    Button(
                        onClick = {
                            if (isSpeaking) {
                                onStopPreview()
                            } else {
                                onPreviewSample(sampleDraft, null)
                            }
                        },
                        enabled = enabled,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSpeaking) CrimsonErrorDark else PurpleAccent500,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("prerecap_voice_play_button"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSpeaking) {
                                stringResource(R.string.nv_preview_stop_btn)
                            } else {
                                stringResource(R.string.nv_preview_btn)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralVoiceAccountCard(
    config: NeuralVoiceConfig,
    cloneState: VoiceCloneUiState,
    onSelectEngine: (NeuralVoiceEngineType) -> Unit,
    onSaveAzureCredentials: (String, String) -> Unit,
    onClearAzureCredentials: () -> Unit,
    onSaveElevenLabsKey: (String) -> Unit,
    onClearElevenLabsKey: () -> Unit,
    onSelectElevenLabsModel: (ElevenLabsModelOption) -> Unit,
    onSelectElevenLabsVoice: (String) -> Unit,
    onPickCloneAudioSample: (String) -> Unit,
    onRemoveClonedVoice: (String) -> Unit,
    onSaveFishCredentials: (String, String) -> Unit,
    onClearFishCredentials: () -> Unit,
    onSaveOpenAiKey: (String) -> Unit,
    onClearOpenAiKey: () -> Unit,
    onUpdateOpenAiStyle: (String) -> Unit,
    onToggleAutoFallback: (Boolean) -> Unit,
    onSelectEdgeVoice: (String) -> Unit = {},
    onActivateEdgeThihaForRecaps: (() -> Unit)? = null,
    onSelectGeminiTtsModel: (GeminiTtsModelOption) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    onUpdateGeminiActingStyle: (String) -> Unit = {},
    isPreviewSpeaking: Boolean = false,
    onPreviewVoice: () -> Unit = {},
    onApplyCreatorStoryPreset: () -> Unit = {},
    onCloneCreatorSampleVoice: (String) -> Unit = {},
    onUseCreatorSampleAsBgm: () -> Unit = {},
    onToggleVoiceCompressor: (Boolean) -> Unit = {},
    onVoiceCompressorStrengthChange: (Float) -> Unit = {},
    onToggleVoiceDeEsser: (Boolean) -> Unit = {},
    onVoiceDeEsserStrengthChange: (Float) -> Unit = {},
    onToggleVoiceReality: (Boolean) -> Unit = {},
    onBreathingRealismChange: (Float) -> Unit = {},
    onEmotionExpressivenessChange: (Float) -> Unit = {},
    onSelectEmotionPreset: (com.example.model.EmotionRealityPreset) -> Unit = {},
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onDownloadAllNaraVoices: () -> Unit = {},
    onDownloadNaraPair: (() -> Unit)? = null,
    onCancelNaraDownload: (String) -> Unit = {},
    onDeleteNaraVoice: (String) -> Unit = {},
    isMicCloneRecording: Boolean = false,
    micCloneElapsedSec: Int = 0,
    onStartMicCloneRecord: (String) -> Unit = {},
    onStopMicCloneRecord: (String) -> Unit = {},
    onCancelMicCloneRecord: () -> Unit = {},
    onSelectClonedVoiceForRecap: ((ClonedVoiceEntry) -> Unit)? = null,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var creatorSamplePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isCreatorSamplePlaying by remember { mutableStateOf(false) }

    fun stopCreatorSamplePlayer() {
        runCatching {
            creatorSamplePlayer?.stop()
            creatorSamplePlayer?.release()
        }
        creatorSamplePlayer = null
        isCreatorSamplePlaying = false
    }

    DisposableEffect(Unit) {
        onDispose { stopCreatorSamplePlayer() }
    }
    var azureKeyDraft by remember { mutableStateOf(config.azureKey) }
    var azureRegionDraft by remember { mutableStateOf(config.azureRegion) }
    var revealAzure by remember { mutableStateOf(false) }

    var elevenKeyDraft by remember { mutableStateOf(config.elevenLabsKey) }
    var revealEleven by remember { mutableStateOf(false) }
    var cloneVoiceNameDraft by remember { mutableStateOf("") }

    var fishKeyDraft by remember { mutableStateOf(config.fishAudioKey) }
    var fishRefDraft by remember { mutableStateOf(config.fishReferenceId) }
    var revealFish by remember { mutableStateOf(false) }

    var geminiStyleDraft by remember { mutableStateOf(config.geminiActingStyle) }

    var openAiKeyDraft by remember { mutableStateOf(config.openAiKey) }
    var openAiStyleDraft by remember { mutableStateOf(config.openAiActingStyle) }
    var revealOpenAi by remember { mutableStateOf(false) }

    var inlineNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config.geminiActingStyle) {
        geminiStyleDraft = config.geminiActingStyle
    }
    LaunchedEffect(config.azureKey, config.azureRegion) {
        if (config.azureKey.isNotEmpty() || azureKeyDraft.isEmpty()) azureKeyDraft = config.azureKey
        azureRegionDraft = config.azureRegion
    }
    LaunchedEffect(config.elevenLabsKey) {
        if (config.elevenLabsKey.isNotEmpty() || elevenKeyDraft.isEmpty()) elevenKeyDraft = config.elevenLabsKey
    }
    LaunchedEffect(config.fishAudioKey, config.fishReferenceId) {
        if (config.fishAudioKey.isNotEmpty() || fishKeyDraft.isEmpty()) fishKeyDraft = config.fishAudioKey
        fishRefDraft = config.fishReferenceId
    }
    LaunchedEffect(config.openAiKey, config.openAiActingStyle) {
        if (config.openAiKey.isNotEmpty() || openAiKeyDraft.isEmpty()) openAiKeyDraft = config.openAiKey
        openAiStyleDraft = config.openAiActingStyle
    }

    val savedMsgAzure = stringResource(R.string.nv_msg_key_saved, "Azure Speech")
    val savedMsgEleven = stringResource(R.string.nv_msg_key_saved, "ElevenLabs")
    val savedMsgFish = stringResource(R.string.nv_msg_key_saved, "Fish Audio")
    val savedMsgOpenAi = stringResource(R.string.nv_msg_key_saved, "OpenAI TTS")

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("neural_voice_account_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.nv_account_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Surface(
                    color = Obsidian950,
                    shape = CircleShape,
                ) {
                    Text(
                        text = config.engine.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.nv_account_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            // Engine Selector Tabs inside Account (only working ready voices shown)
            val accountEngines = remember(config) {
                NeuralVoicePresets.selectableEnginesFor(config)
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                accountEngines.forEach { engine ->
                    val active = config.engine == engine
                    val ready = config.isEngineReady(engine)
                    Surface(
                        color = if (active) GoldTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectEngine(engine) }
                            .testTag("account_nv_engine_${engine.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (ready && engine != NeuralVoiceEngineType.DEVICE_TTS) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccessDark,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = engine.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Gold300 else PureWhite,
                            )
                        }
                    }
                }
            }

            inlineNotice?.let { notice ->
                Surface(
                    color = EmeraldTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            // Auto-Fallback toggle
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.nv_auto_fallback_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = config.autoFallbackToDevice,
                        onCheckedChange = onToggleAutoFallback,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                    )
                }
            }

            VoiceMasteringModeCard(
                config = config,
                onToggleCompressor = onToggleVoiceCompressor,
                onCompressorStrengthChange = onVoiceCompressorStrengthChange,
                onToggleDeEsser = onToggleVoiceDeEsser,
                onDeEsserStrengthChange = onVoiceDeEsserStrengthChange,
                onToggleVoiceReality = onToggleVoiceReality,
                onBreathingRealismChange = onBreathingRealismChange,
                onEmotionExpressivenessChange = onEmotionExpressivenessChange,
                onSelectEmotionPreset = onSelectEmotionPreset,
            )

            // Test Current Voice Right in Account Studio
            Button(
                onClick = onPreviewVoice,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPreviewSpeaking) CrimsonErrorDark else PurpleAccent500,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("account_nv_preview_button"),
            ) {
                Icon(
                    imageVector = if (isPreviewSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPreviewSpeaking) {
                        stringResource(R.string.nv_preview_stop_btn)
                    } else {
                        "${stringResource(R.string.nv_preview_btn)} (${config.engine.displayName})"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            HorizontalDivider(color = PurpleBorder)

            // Built-in Uploaded ချမ်း (Chan) Story Voice Sample (.mp3 bundled in res/raw)
            val isCreatorPresetSelected =
                config.engine == NeuralVoiceEngineType.EDGE_TTS &&
                    config.edgeVoiceName == "my-MM-ThihaNeural#chan"
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (isCreatorPresetSelected) 1.5.dp else 1.dp,
                    color = if (isCreatorPresetSelected) Gold400 else PurpleAccent400.copy(alpha = 0.6f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nv_creator_sample_card"),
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.nv_creator_sample_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        Surface(
                            color = GoldTintDark,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = stringResource(R.string.nv_creator_sample_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.nv_creator_sample_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isCreatorSamplePlaying) {
                                    stopCreatorSamplePlayer()
                                } else {
                                    stopCreatorSamplePlayer()
                                    val mp = runCatching {
                                        MediaPlayer.create(context, R.raw.creator_burmese_story_voice)
                                    }.getOrNull()
                                    if (mp != null) {
                                        mp.setOnCompletionListener {
                                            runCatching { it.release() }
                                            if (creatorSamplePlayer === mp) {
                                                creatorSamplePlayer = null
                                            }
                                            isCreatorSamplePlaying = false
                                        }
                                        runCatching {
                                            mp.start()
                                            creatorSamplePlayer = mp
                                            isCreatorSamplePlaying = true
                                        }.onFailure {
                                            runCatching { mp.release() }
                                            isCreatorSamplePlaying = false
                                        }
                                    }
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (isCreatorSamplePlaying) CrimsonErrorDark else Gold400.copy(alpha = 0.8f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isCreatorSamplePlaying) CrimsonTintDark else PurpleCardElevated,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_creator_sample_play_button"),
                        ) {
                            Icon(
                                imageVector = if (isCreatorSamplePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isCreatorSamplePlaying) CrimsonErrorDark else Gold400,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCreatorSamplePlaying) {
                                    stringResource(R.string.nv_creator_sample_stop_btn)
                                } else {
                                    stringResource(R.string.nv_creator_sample_play_btn)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCreatorSamplePlaying) CrimsonErrorDark else Gold300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Button(
                            onClick = {
                                stopCreatorSamplePlayer()
                                onApplyCreatorStoryPreset()
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCreatorPresetSelected) EmeraldSuccessDark else Gold400,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_creator_sample_apply_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.nv_creator_sample_apply_preset_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val isCloningSample = cloneState is VoiceCloneUiState.Cloning
                        OutlinedButton(
                            onClick = {
                                stopCreatorSamplePlayer()
                                onCloneCreatorSampleVoice(
                                    cloneVoiceNameDraft.trim().ifBlank { "ချမ်း (Chan)" },
                                )
                            },
                            enabled = !isCloningSample,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, PurpleAccent400),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_creator_sample_clone_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = PurpleAccent300,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.nv_creator_sample_clone_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                stopCreatorSamplePlayer()
                                onUseCreatorSampleAsBgm()
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_creator_sample_bgm_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.nv_creator_sample_bgm_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Free 1-Tap Instant Voice Clone Studio (Zero ElevenLabs Key Required)
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nv_free_clone_studio_box"),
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = stringResource(R.string.nv_clone_studio_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                        Text(
                            text = if (config.hasElevenLabsKey) "Free + EL ✓" else "No Key ✓",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                        )
                    }

                    Text(
                        text = stringResource(R.string.nv_clone_mic_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )

                    OutlinedTextField(
                        value = cloneVoiceNameDraft,
                        onValueChange = { cloneVoiceNameDraft = it },
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.nv_clone_name_label),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.nv_clone_name_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nv_clone_name_input"),
                    )

                    val isCloning = cloneState is VoiceCloneUiState.Cloning

                    // 1-Tap Direct Mic Voice Sample Recording
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val resolvedName = cloneVoiceNameDraft.trim().ifBlank { "My Recap Voice" }
                                if (isMicCloneRecording) {
                                    onStopMicCloneRecord(resolvedName)
                                } else {
                                    stopCreatorSamplePlayer()
                                    onStartMicCloneRecord(resolvedName)
                                }
                            },
                            enabled = !isCloning,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMicCloneRecording) CrimsonTintDark else Gold400,
                                contentColor = if (isMicCloneRecording) CrimsonErrorDark else Obsidian950,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_clone_mic_record_button"),
                        ) {
                            Icon(
                                imageVector = if (isMicCloneRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMicCloneRecording) {
                                    stringResource(
                                        R.string.nv_clone_mic_stop_btn,
                                        micCloneElapsedSec,
                                        MicVoiceSampleRecorder.MAX_DURATION_SEC,
                                    )
                                } else {
                                    stringResource(R.string.nv_clone_mic_start_btn)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (isMicCloneRecording) {
                            OutlinedButton(
                                onClick = onCancelMicCloneRecord,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("nv_clone_mic_cancel_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.nv_clone_mic_cancel_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonErrorDark,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onPickCloneAudioSample(
                                cloneVoiceNameDraft.trim().ifBlank { "My Recap Voice" }
                            )
                        },
                        enabled = !isCloning && !isMicCloneRecording,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurpleAccent500,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("nv_clone_pick_audio_button"),
                    ) {
                        if (isCloning) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.nv_clone_in_progress),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.nv_clone_pick_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            stopCreatorSamplePlayer()
                            onCloneCreatorSampleVoice(
                                cloneVoiceNameDraft.trim().ifBlank { "ချမ်း (Chan)" }
                            )
                        },
                        enabled = !isCloning && !isMicCloneRecording,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = GoldTintDark.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("nv_clone_creator_sample_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.nv_creator_sample_clone_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }

                    when (cloneState) {
                        is VoiceCloneUiState.Success -> {
                            val msgRes = if (cloneState.entry.provider == NeuralVoiceEngineType.EDGE_TTS) {
                                R.string.nv_msg_free_clone_success
                            } else {
                                R.string.nv_msg_clone_success
                            }
                            Surface(
                                color = EmeraldTintDark,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(msgRes, cloneState.entry.name),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccessDark,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                        is VoiceCloneUiState.Error -> {
                            Surface(
                                color = CrimsonTintDark,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = cloneState.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonErrorDark,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                        else -> Unit
                    }

                    if (config.clonedVoices.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.nv_cloned_list_label, config.clonedVoices.size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        config.clonedVoices.forEach { clone ->
                            val isActiveClone = when (clone.provider) {
                                NeuralVoiceEngineType.EDGE_TTS -> config.edgeVoiceName == clone.voiceId
                                NeuralVoiceEngineType.FISH_AUDIO -> config.fishReferenceId == clone.voiceId
                                else -> config.elevenLabsVoiceId == clone.voiceId
                            }
                            Surface(
                                color = if (isActiveClone) GoldTintDark else PurpleCardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isActiveClone) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (onSelectClonedVoiceForRecap != null) {
                                            onSelectClonedVoiceForRecap(clone)
                                        } else {
                                            val clonePreset = NeuralVoicePreset(
                                                id = "clone_${clone.voiceId}",
                                                engine = clone.provider,
                                                label = clone.name,
                                                subtitle = "",
                                                isFemale = NeuralVoicePresets.isFemaleVoice(clone.provider, clone.voiceId),
                                                voiceIdOrName = clone.voiceId,
                                                isBurmeseNative = true,
                                            )
                                            if (onSelectPresetAndPreview != null) {
                                                onSelectPresetAndPreview(clonePreset)
                                            } else {
                                                when (clone.provider) {
                                                    NeuralVoiceEngineType.EDGE_TTS -> {
                                                        onSelectEdgeVoice(clone.voiceId)
                                                        onSelectEngine(NeuralVoiceEngineType.EDGE_TTS)
                                                    }
                                                    NeuralVoiceEngineType.FISH_AUDIO -> {
                                                        onSelectEngine(NeuralVoiceEngineType.FISH_AUDIO)
                                                    }
                                                    else -> {
                                                        onSelectElevenLabsVoice(clone.voiceId)
                                                        onSelectEngine(NeuralVoiceEngineType.ELEVENLABS)
                                                    }
                                                }
                                            }
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isActiveClone) "${clone.name} • ✓" else clone.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActiveClone) Gold300 else PureWhite,
                                        )
                                        Text(
                                            text = when {
                                                isActiveClone -> stringResource(R.string.nv_clone_active_badge)
                                                clone.provider == NeuralVoiceEngineType.EDGE_TTS -> "Free Edge Clone (Key မလို)"
                                                else -> "ElevenLabs • ID: ${clone.voiceId.take(12)}…"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActiveClone || clone.provider == NeuralVoiceEngineType.EDGE_TTS) {
                                                EmeraldSuccessDark
                                            } else {
                                                Slate400
                                            },
                                        )
                                    }
                                    if (onSelectClonedVoiceForRecap != null) {
                                        IconButton(
                                            onClick = { onSelectClonedVoiceForRecap(clone) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("nv_clone_test_btn_${clone.voiceId.take(16)}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = stringResource(R.string.nv_clone_test_voice_btn),
                                                tint = Gold400,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveClonedVoice(clone.voiceId) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove cloned voice ${clone.name}",
                                            tint = CrimsonErrorDark,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Offline Nara Mini v1 Neural Model (`YeeNyunn/nara-mini-v1`)
            NaraMiniModelCard(
                config = config,
                downloadStates = naraDownloadStates,
                onSelectVoice = onSelectNaraVoice,
                onSelectPresetAndPreview = onSelectPresetAndPreview,
                onSelectEngine = onSelectEngine,
                onDownloadVoice = onDownloadNaraVoice,
                onDownloadAllVoices = onDownloadAllNaraVoices,
                onCancelDownload = onCancelNaraDownload,
                onDeleteVoice = onDeleteNaraVoice,
                onDownloadPair = onDownloadNaraPair,
            )

            // Free Edge Neural TTS Voices (Zero API Key)
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nv_edge_free_box"),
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = stringResource(R.string.nv_edge_box_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = EmeraldTintDark,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "100% Free ✓",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.nv_edge_box_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccessDark,
                    )

                    val isEdgeThihaActive = config.engine == NeuralVoiceEngineType.EDGE_TTS &&
                        config.edgeVoiceName.equals(NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE, ignoreCase = true)

                    Surface(
                        color = PurpleCardElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isEdgeThihaActive) EmeraldSuccessDark.copy(alpha = 0.65f) else Gold400.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_edge_thiha_recap_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isEdgeThihaActive) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }

                    if (isEdgeThihaActive) {
                        Surface(
                            color = EmeraldTintDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nv_edge_thiha_connected_badge"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccessDark,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.nv_edge_thiha_connected_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccessDark,
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                if (onActivateEdgeThihaForRecaps != null) {
                                    onActivateEdgeThihaForRecaps()
                                } else {
                                    onSelectEdgeVoice(NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE)
                                    onSelectEngine(NeuralVoiceEngineType.EDGE_TTS)
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccessDark,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("nv_edge_thiha_connect_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.nv_edge_thiha_connect_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val cleanEdgePresets = remember {
                        NeuralVoicePresets.uiSelectablePresetsFor(NeuralVoiceEngineType.EDGE_TTS)
                    }
                    val edgeBurmeseMale = remember(cleanEdgePresets) {
                        cleanEdgePresets.filter { !it.isFemale && it.isBurmeseNative }
                    }
                    val edgeBurmeseFemale = remember(cleanEdgePresets) {
                        cleanEdgePresets.filter { it.isFemale && it.isBurmeseNative }
                    }

                    Text(
                        text = stringResource(R.string.nv_burmese_male_voices_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        edgeBurmeseMale.forEach { preset ->
                            val picked = config.edgeVoiceName == preset.voiceIdOrName
                            Surface(
                                color = if (picked) GoldTintDark else PurpleCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (picked) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (onSelectPresetAndPreview != null) {
                                            onSelectPresetAndPreview(preset)
                                        } else {
                                            onSelectEdgeVoice(preset.voiceIdOrName)
                                            onSelectEngine(NeuralVoiceEngineType.EDGE_TTS)
                                        }
                                    }
                                    .testTag("account_edge_voice_${preset.id}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) Gold300 else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.nv_burmese_female_voices_header),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PurpleAccent300,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        edgeBurmeseFemale.forEach { preset ->
                            val picked = config.edgeVoiceName == preset.voiceIdOrName
                            Surface(
                                color = if (picked) PurpleTintDark else PurpleCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (picked) PurpleAccent300 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (onSelectPresetAndPreview != null) {
                                            onSelectPresetAndPreview(preset)
                                        } else {
                                            onSelectEdgeVoice(preset.voiceIdOrName)
                                            onSelectEngine(NeuralVoiceEngineType.EDGE_TTS)
                                        }
                                    }
                                    .testTag("account_edge_voice_${preset.id}"),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (picked) PureWhite else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 1) Azure Speech Burmese Neural Credentials
            VoiceKeyCredentialBox(
                title = "1. Azure Burmese Neural (my-MM-NilarNeural / ThihaNeural)",
                isConfigured = config.hasAzureKey,
                keyDraft = azureKeyDraft,
                revealKey = revealAzure,
                keyPlaceholder = stringResource(R.string.nv_azure_key_hint),
                inputTag = "nv_azure_key_input",
                saveTag = "nv_azure_key_save",
                onKeyDraftChange = { azureKeyDraft = it },
                onToggleReveal = { revealAzure = !revealAzure },
                onPasteClick = {
                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { azureKeyDraft = it }
                },
                onSaveClick = {
                    onSaveAzureCredentials(azureKeyDraft, azureRegionDraft)
                    inlineNotice = savedMsgAzure
                },
                onClearClick = {
                    azureKeyDraft = ""
                    onClearAzureCredentials()
                },
                extraContent = {
                    OutlinedTextField(
                        value = azureRegionDraft,
                        onValueChange = { azureRegionDraft = it },
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.nv_azure_region_label),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NeuralVoiceConfig.AZURE_REGIONS.forEach { region ->
                            val picked = azureRegionDraft.equals(region, ignoreCase = true)
                            Surface(
                                color = if (picked) PurpleTintDark else PurpleCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (picked) PurpleAccent400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { azureRegionDraft = region },
                            ) {
                                Text(
                                    text = region,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (picked) PureWhite else Slate400,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                },
            )

            // 2) ElevenLabs (Optional Cloud Key for Ultra-Human TTS)
            VoiceKeyCredentialBox(
                title = "2. ElevenLabs (Optional Cloud Key — Free Clone ကို Key မလိုဘဲ အပေါ်တွင် သုံးနိုင်သည်)",
                isConfigured = config.hasElevenLabsKey,
                keyDraft = elevenKeyDraft,
                revealKey = revealEleven,
                keyPlaceholder = stringResource(R.string.nv_elevenlabs_key_hint),
                inputTag = "nv_elevenlabs_key_input",
                saveTag = "nv_elevenlabs_key_save",
                onKeyDraftChange = { elevenKeyDraft = it },
                onToggleReveal = { revealEleven = !revealEleven },
                onPasteClick = {
                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { elevenKeyDraft = it }
                },
                onSaveClick = {
                    onSaveElevenLabsKey(elevenKeyDraft)
                    inlineNotice = savedMsgEleven
                },
                onClearClick = {
                    elevenKeyDraft = ""
                    onClearElevenLabsKey()
                },
                extraContent = {
                    Text(
                        text = stringResource(R.string.nv_elevenlabs_model_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ElevenLabsModelOption.entries.forEach { option ->
                            val selected = config.elevenLabsModel == option
                            Surface(
                                color = if (selected) GoldTintDark else PurpleCardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSelectElevenLabsModel(option) }
                                    .testTag("nv_elevenlabs_model_${option.name}"),
                            ) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Gold300 else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = if (config.elevenLabsModel.supportsBurmese) {
                            "✓ ဤ Model (${config.elevenLabsModel.modelId}) သည် မြန်မာဘာသာ (my) ကို Support လုပ်ပါသည်"
                        } else {
                            "ℹ မြန်မာစာ ဖတ်ရန် Eleven v4 သို့မဟုတ် Eleven v4 Turbo ကို ရွေးချယ်ပါ"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (config.elevenLabsModel.supportsBurmese) EmeraldSuccessDark else Slate400,
                    )
                },
            )

            // 3) Fish Audio S1
            VoiceKeyCredentialBox(
                title = "3. Fish Audio (Fast Clone & Expressive Storytelling)",
                isConfigured = config.hasFishKey,
                keyDraft = fishKeyDraft,
                revealKey = revealFish,
                keyPlaceholder = stringResource(R.string.nv_fish_key_hint),
                inputTag = "nv_fish_key_input",
                saveTag = "nv_fish_key_save",
                onKeyDraftChange = { fishKeyDraft = it },
                onToggleReveal = { revealFish = !revealFish },
                onPasteClick = {
                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { fishKeyDraft = it }
                },
                onSaveClick = {
                    onSaveFishCredentials(fishKeyDraft, fishRefDraft)
                    inlineNotice = savedMsgFish
                },
                onClearClick = {
                    fishKeyDraft = ""
                    onClearFishCredentials()
                },
                extraContent = {
                    OutlinedTextField(
                        value = fishRefDraft,
                        onValueChange = { fishRefDraft = it },
                        singleLine = true,
                        label = {
                            Text(
                                text = stringResource(R.string.nv_fish_ref_label),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )

            // 4) OpenAI gpt-4o-mini-tts (Voice Acting Instruction)
            VoiceKeyCredentialBox(
                title = "4. OpenAI gpt-4o-mini-tts (Emotion & Acting Prompt)",
                isConfigured = config.hasOpenAiKey,
                keyDraft = openAiKeyDraft,
                revealKey = revealOpenAi,
                keyPlaceholder = stringResource(R.string.nv_openai_key_hint),
                inputTag = "nv_openai_key_input",
                saveTag = "nv_openai_key_save",
                onKeyDraftChange = { openAiKeyDraft = it },
                onToggleReveal = { revealOpenAi = !revealOpenAi },
                onPasteClick = {
                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { openAiKeyDraft = it }
                },
                onSaveClick = {
                    onSaveOpenAiKey(openAiKeyDraft)
                    onUpdateOpenAiStyle(openAiStyleDraft)
                    inlineNotice = savedMsgOpenAi
                },
                onClearClick = {
                    openAiKeyDraft = ""
                    onClearOpenAiKey()
                },
                extraContent = {
                    OutlinedTextField(
                        value = openAiStyleDraft,
                        onValueChange = {
                            openAiStyleDraft = it
                            onUpdateOpenAiStyle(it)
                        },
                        minLines = 2,
                        maxLines = 3,
                        label = {
                            Text(
                                text = stringResource(R.string.nv_openai_style_label),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
    }
}

@Composable
private fun VoiceKeyCredentialBox(
    title: String,
    isConfigured: Boolean,
    keyDraft: String,
    revealKey: Boolean,
    keyPlaceholder: String,
    inputTag: String,
    saveTag: String,
    onKeyDraftChange: (String) -> Unit,
    onToggleReveal: () -> Unit,
    onPasteClick: () -> Unit,
    onSaveClick: () -> Unit,
    onClearClick: () -> Unit,
    extraContent: @Composable () -> Unit = {},
) {
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isConfigured) EmeraldSuccessDark.copy(alpha = 0.55f) else PurpleBorder),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Text(
                    text = if (isConfigured) "Ready" else "Not Set",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isConfigured) EmeraldSuccessDark else Slate400,
                )
            }

            OutlinedTextField(
                value = keyDraft,
                onValueChange = onKeyDraftChange,
                singleLine = true,
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = keyPlaceholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPasteClick) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.ai_key_paste_cd),
                                tint = PurpleAccent300,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealKey) "Hide key" else "Show key",
                                tint = Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold400,
                    unfocusedBorderColor = PurpleBorder,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    cursorColor = Gold400,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(inputTag),
            )

            extraContent()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSaveClick,
                    enabled = keyDraft.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(saveTag),
                ) {
                    Text(
                        text = stringResource(R.string.local_api_key_save),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (isConfigured) {
                    OutlinedButton(
                        onClick = onClearClick,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = stringResource(R.string.local_api_key_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400,
                        )
                    }
                }
            }
        }
    }
}
