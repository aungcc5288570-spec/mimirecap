package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NaraVoiceDownloadState
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.TtsPlaybackState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

internal const val VOICE_ID_THIHA_NEURAL = "my-MM-ThihaNeural"
internal const val VOICE_ID_NILAR_NEURAL = "my-MM-NilarNeural"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BurmeseTextTtsPlayerBar(
    selectedVoice: BurmeseVoiceProfile,
    ttsState: TtsPlaybackState,
    enabled: Boolean = true,
    onSelectVoice: (BurmeseVoiceProfile) -> Unit,
    onSelectEdgeVoice: (String) -> Unit,
    onTogglePlayAudio: () -> Unit,
    dropdownTestTag: String = "text_output_voice_dropdown",
    playButtonTestTag: String = "text_output_listen_play_btn",
    spinnerTestTag: String = "tts_loading_spinner",
    isNaraFallbackReady: Boolean = false,
    naraDownloadState: NaraVoiceDownloadState? = null,
    onDownloadNaraOffline: ((String) -> Unit)? = null,
    neuralVoiceConfig: NeuralVoiceConfig? = null,
    onSelectClonedVoice: ((ClonedVoiceEntry) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeClone = remember(neuralVoiceConfig) {
        neuralVoiceConfig?.clonedVoices?.firstOrNull { clone ->
            when (clone.provider) {
                NeuralVoiceEngineType.EDGE_TTS ->
                    neuralVoiceConfig.engine == NeuralVoiceEngineType.EDGE_TTS &&
                        neuralVoiceConfig.edgeVoiceName == clone.voiceId
                NeuralVoiceEngineType.ELEVENLABS ->
                    neuralVoiceConfig.engine == NeuralVoiceEngineType.ELEVENLABS &&
                        neuralVoiceConfig.elevenLabsVoiceId == clone.voiceId
                NeuralVoiceEngineType.FISH_AUDIO ->
                    neuralVoiceConfig.engine == NeuralVoiceEngineType.FISH_AUDIO &&
                        neuralVoiceConfig.fishReferenceId == clone.voiceId
                else -> false
            }
        }
    }
    val selectedVoiceLabel = when {
        activeClone != null -> "🎙️ ${activeClone.name}"
        selectedVoice == BurmeseVoiceProfile.THIHA -> stringResource(R.string.tts_voice_dropdown_thiha)
        else -> stringResource(R.string.tts_voice_dropdown_nilar)
    }
    val recommendedNaraVoice = if (selectedVoice == BurmeseVoiceProfile.NILA) {
        NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE
    } else {
        NeuralVoiceConfig.DEFAULT_NARA_VOICE_MALE
    }

    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("burmese_text_tts_player_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Box {
                OutlinedButton(
                    onClick = { menuExpanded = true },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = GoldTintDark.copy(alpha = 0.45f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(dropdownTestTag),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedVoiceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = Obsidian800,
                ) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tts_voice_dropdown_thiha),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedVoice == BurmeseVoiceProfile.THIHA) Gold300 else PureWhite,
                                )
                                Text(
                                    text = VOICE_ID_THIHA_NEURAL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                        },
                        trailingIcon = if (selectedVoice == BurmeseVoiceProfile.THIHA) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectEdgeVoice(VOICE_ID_THIHA_NEURAL)
                            onSelectVoice(BurmeseVoiceProfile.THIHA)
                        },
                        modifier = Modifier.testTag("voice_dropdown_item_thiha"),
                    )

                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = stringResource(R.string.tts_voice_dropdown_nilar),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedVoice == BurmeseVoiceProfile.NILA) Gold300 else PureWhite,
                                )
                                Text(
                                    text = VOICE_ID_NILAR_NEURAL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                        },
                        trailingIcon = if (selectedVoice == BurmeseVoiceProfile.NILA) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectEdgeVoice(VOICE_ID_NILAR_NEURAL)
                            onSelectVoice(BurmeseVoiceProfile.NILA)
                        },
                        modifier = Modifier.testTag("voice_dropdown_item_nilar"),
                    )

                    val clonedVoices = neuralVoiceConfig?.clonedVoices.orEmpty()
                    if (clonedVoices.isNotEmpty() && onSelectClonedVoice != null) {
                        HorizontalDivider(color = PurpleBorder)
                        clonedVoices.forEach { clone ->
                            val isSelectedClone = activeClone?.voiceId == clone.voiceId
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "🎙️ ${clone.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelectedClone) Gold300 else PureWhite,
                                        )
                                        Text(
                                            text = if (clone.provider == NeuralVoiceEngineType.EDGE_TTS) {
                                                "Cloned Voice (Free)"
                                            } else {
                                                "${clone.provider.displayName} Clone"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate400,
                                        )
                                    }
                                },
                                trailingIcon = if (isSelectedClone) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSelectClonedVoice(clone)
                                },
                                modifier = Modifier.testTag("voice_dropdown_clone_${clone.voiceId.take(18)}"),
                            )
                        }
                    }
                }
            }

            when {
                ttsState.isLoading -> {
                    OutlinedButton(
                        onClick = onTogglePlayAudio,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.2.dp, Gold400),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Obsidian800,
                            contentColor = Gold300,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag(playButtonTestTag),
                    ) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .size(18.dp)
                                .testTag(spinnerTestTag),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tts_generating_audio_spinner),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            maxLines = 1,
                        )
                    }
                }

                ttsState.isSpeaking -> {
                    OutlinedButton(
                        onClick = onTogglePlayAudio,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.2.dp, Gold400),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Obsidian800,
                            contentColor = Gold300,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag(playButtonTestTag),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tts_stop_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            maxLines = 1,
                        )
                    }
                }

                else -> {
                    Button(
                        onClick = onTogglePlayAudio,
                        enabled = enabled,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag(playButtonTestTag),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tts_listen_play_audio_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
            }

            if (!ttsState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tts_error_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = ttsState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonErrorDark,
                            )
                        }
                        if (onDownloadNaraOffline != null && !isNaraFallbackReady) {
                            if (naraDownloadState is NaraVoiceDownloadState.Downloading) {
                                Text(
                                    text = stringResource(
                                        R.string.nv_nara_downloading,
                                        (naraDownloadState.progress * 100f).toInt(),
                                        naraDownloadState.voiceId,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300,
                                )
                                LinearProgressIndicator(
                                    progress = { naraDownloadState.progress.coerceIn(0f, 1f) },
                                    color = Gold400,
                                    trackColor = Obsidian950,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape),
                                )
                            } else {
                                TextButton(
                                    onClick = { onDownloadNaraOffline(recommendedNaraVoice) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tts_error_download_nara_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.tts_download_nara_offline_btn,
                                            recommendedNaraVoice,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!ttsState.statusNotice.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = ttsState.statusNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
