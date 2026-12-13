package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.ManualGeminiTranslateEngine
import com.example.data.SrtFormatter
import com.example.model.ExternalWebAiTarget
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiValidationStatus
import com.example.model.ManualGeminiWorkflowState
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
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualGeminiTranslateCard(
    state: ManualGeminiWorkflowState,
    onCopyAndMark: (openedExternal: Boolean) -> Unit,
    onPastedTextChange: (String) -> Unit,
    onContinueClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSelectPromptPreset: (ManualAiPromptPreset) -> Unit = {},
    onSelectWebAiTarget: (ExternalWebAiTarget) -> Unit = {},
    onToggleChunkMode: (Boolean) -> Unit = {},
    onSelectChunkIndex: (Int) -> Unit = {},
    onToggleSpeakerContext: (Boolean) -> Unit = {},
    onAutoTimedContinueClick: () -> Unit = {},
) {
    val context = LocalContext.current

    fun copyToClipboard(payload: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Mini Recap AI Prompt", payload))
    }

    fun openExternalAi(target: ExternalWebAiTarget): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target.webUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun pasteFromClipboard(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    AnimatedVisibility(visible = state.isOpen) {
        Surface(
            color = PurpleCardSurface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.7f)),
            tonalElevation = 2.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("manual_gemini_card"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleTintDark)
                                .border(1.dp, Gold400.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.manual_gemini_open_btn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.manual_gemini_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = PurpleAccent300,
                            )
                        }
                    }

                    IconButton(
                        onClick = onStopClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manual_gemini_close_icon_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.manual_gemini_stop_btn),
                            tint = Slate400,
                        )
                    }
                }

                // Preparing spinner or Error banner
                if (state.isPreparingTranscript) {
                    Surface(
                        color = Obsidian950,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_gemini_preparing_box"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = state.prepareStatusMessage ?: stringResource(R.string.manual_gemini_preparing),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onStopClick,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(
                                    text = stringResource(R.string.manual_gemini_stop_btn),
                                    color = CrimsonErrorDark,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    return@Column
                }

                if (!state.prepareError.isNullOrBlank()) {
                    Surface(
                        color = CrimsonTintDark,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_gemini_error_box"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                    text = state.prepareError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                OutlinedButton(
                                    onClick = onStopClick,
                                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("manual_gemini_stop_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.manual_gemini_stop_btn),
                                        color = PureWhite,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                    return@Column
                }

                // =====================================================================
                // CHUNK / SEGMENT PROGRESS & SPEAKER CONTEXT CARD
                // =====================================================================
                val possibleChunks = ManualGeminiTranslateEngine.computeTotalChunks(
                    totalLines = state.sourceLines.size,
                    chunkSize = state.chunkSizeLines,
                )
                val showChunkProgress = state.chunkModeEnabled || state.totalChunks > 1 || possibleChunks > 1
                if (showChunkProgress || !state.speakerContextSummary.isNullOrBlank()) {
                    val activeTotalChunks = if (state.chunkModeEnabled) state.totalChunks.coerceAtLeast(1) else 1
                    val completedCount = if (state.chunkModeEnabled) {
                        state.completedChunkCount.coerceIn(0, activeTotalChunks)
                    } else if (state.parsedResult.isPassed) {
                        1
                    } else {
                        0
                    }
                    val fraction = (completedCount.toFloat() / activeTotalChunks.toFloat()).coerceIn(0f, 1f)
                    val displayPercent = max(1, (fraction * 100f).toInt().coerceIn(0, 100))

                    Surface(
                        color = Obsidian950,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_ai_chunk_progress_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (state.chunkModeEnabled || state.totalChunks > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.processing_writer_running,
                                            state.selectedWebAiTarget.label,
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manual_ai_writer_title"),
                                    )
                                    Surface(
                                        color = GoldTintDark,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                                    ) {
                                        Text(
                                            text = "$displayPercent%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                                .testTag("manual_ai_chunk_percent"),
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { fraction.coerceAtLeast(0.02f) },
                                    color = Gold400,
                                    trackColor = Obsidian900,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .testTag("manual_ai_chunk_progress_bar"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.processing_chunk_progress_count,
                                            activeTotalChunks,
                                            completedCount,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        modifier = Modifier.testTag("manual_ai_chunk_counter"),
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.processing_current_chunk_badge,
                                            (state.currentChunkIndex + 1).coerceIn(1, activeTotalChunks),
                                            activeTotalChunks,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PurpleAccent300,
                                    )
                                }
                            }

                            if (possibleChunks > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.manual_ai_chunk_mode_toggle, possibleChunks),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate200,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = state.chunkModeEnabled,
                                        onCheckedChange = onToggleChunkMode,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Obsidian950,
                                            checkedTrackColor = Gold400,
                                        ),
                                        modifier = Modifier.testTag("manual_ai_chunk_mode_switch"),
                                    )
                                }
                            }

                            if (!state.speakerContextSummary.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("manual_ai_speaker_context_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.processing_speaker_context_badge,
                                                state.speakerContextSummary,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Switch(
                                        checked = state.includeSpeakerContextInPrompt,
                                        onCheckedChange = onToggleSpeakerContext,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Obsidian950,
                                            checkedTrackColor = Gold400,
                                        ),
                                        modifier = Modifier.testTag("manual_ai_speaker_context_switch"),
                                    )
                                }
                            }

                            Surface(
                                color = CrimsonTintDark.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_ai_keep_open_warning"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.processing_keep_open_warning),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }

                // =====================================================================
                // STEP (1) - Transcript Copy & Open Gemini
                // =====================================================================
                Surface(
                    color = Obsidian950,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val previewLines = if (state.chunkModeEnabled && state.totalChunks > 1) {
                            ManualGeminiTranslateEngine.sliceLinesForChunk(
                                sourceLines = state.sourceLines,
                                chunkIndex = state.currentChunkIndex,
                                chunkSize = state.chunkSizeLines,
                            )
                        } else {
                            state.sourceLines
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.manual_gemini_step1_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = GoldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = if (state.chunkModeEnabled && state.totalChunks > 1) {
                                        "${previewLines.size}/${state.sourceLines.size} lines"
                                    } else {
                                        "${state.sourceLines.size} lines"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.manual_gemini_transcript_ready_count,
                                state.sourceLines.size,
                                SrtFormatter.formatDurationReadable(state.sourceDurationMs),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                        )

                        // Ready-Made Prompt Mode Chips (Recap / ဘာသာပြန် / စာတန်းထိုး / Hook Title ၃ မျိုး)
                        Text(
                            text = stringResource(R.string.manual_ai_preset_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PurpleAccent300,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ManualAiPromptPreset.entries.forEach { preset ->
                                val selected = state.selectedPromptPreset == preset
                                Surface(
                                    onClick = { onSelectPromptPreset(preset) },
                                    color = if (selected) PurpleTintDark else Obsidian900,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) Gold400 else PurpleBorder,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("manual_ai_preset_${preset.name}"),
                                ) {
                                    Text(
                                        text = preset.labelMm,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Gold300 else Slate200,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        // Preview of ready-made prompt header + transcript lines (timestamps/line numbers preserved)
                        Surface(
                            color = Obsidian900,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 180.dp)
                                .testTag("manual_gemini_transcript_preview"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Ready-Made Prompt: ${state.selectedPromptPreset.labelMm} (${state.selectedPromptPreset.badgeShort})" +
                                        (if (state.chunkModeEnabled && state.totalChunks > 1) " • Part ${state.currentChunkIndex + 1}/${state.totalChunks}" else "") +
                                        (if (state.hasTimestamps) " • Timestamps Included" else "") +
                                        (if (state.includeSpeakerContextInPrompt && !state.speakerContextSummary.isNullOrBlank()) " • Speakers" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                                val promptHeaderPreview = state.copyPayloadText
                                    .lineSequence()
                                    .filter { it.startsWith("Task:") || it.startsWith("Preset Mode:") }
                                    .take(2)
                                    .joinToString("\n")
                                if (promptHeaderPreview.isNotBlank()) {
                                    Text(
                                        text = promptHeaderPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PurpleAccent300,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                HorizontalDivider(
                                    color = PurpleBorder.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(vertical = 2.dp),
                                )
                                previewLines.take(25).forEach { line ->
                                    val prefix = if (!line.timestampLabel.isNullOrBlank()) {
                                        "${line.lineNumber}. [${line.timestampLabel}] "
                                    } else {
                                        "${line.lineNumber}. "
                                    }
                                    val speakerPrefix = line.speakerLabel?.takeIf { state.includeSpeakerContextInPrompt && it.isNotBlank() }
                                        ?.let { sp ->
                                            if (line.text.startsWith("[$sp]", ignoreCase = true) || line.text.startsWith("$sp:", ignoreCase = true)) {
                                                ""
                                            } else {
                                                "[$sp] "
                                            }
                                        }.orEmpty()
                                    Text(
                                        text = "$prefix$speakerPrefix${line.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (previewLines.size > 25) {
                                    Text(
                                        text = "… (+${previewLines.size - 25} more lines included in Copy payload)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PurpleAccent300,
                                    )
                                }
                            }
                        }

                        // Target Web AI selector (Gemini / ChatGPT / Web AI)
                        Text(
                            text = stringResource(R.string.manual_ai_target_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PurpleAccent300,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ExternalWebAiTarget.entries.forEach { target ->
                                val selected = state.selectedWebAiTarget == target
                                Surface(
                                    onClick = { onSelectWebAiTarget(target) },
                                    color = if (selected) GoldTintDark else Obsidian900,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) Gold400 else PurpleBorder,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("manual_ai_target_${target.name}"),
                                ) {
                                    Text(
                                        text = target.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Gold300 else Slate200,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }

                        val copyAndOpenLabel = if (state.selectedWebAiTarget == ExternalWebAiTarget.GEMINI) {
                            stringResource(R.string.manual_gemini_copy_and_open_btn)
                        } else {
                            stringResource(R.string.manual_ai_copy_and_open_target_btn, state.selectedWebAiTarget.label)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    copyToClipboard(state.copyPayloadText)
                                    val opened = openExternalAi(state.selectedWebAiTarget)
                                    onCopyAndMark(opened)
                                },
                                enabled = state.copyPayloadText.isNotBlank(),
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_gemini_copy_open_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = copyAndOpenLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(state.copyPayloadText)
                                    onCopyAndMark(false)
                                },
                                enabled = state.copyPayloadText.isNotBlank(),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, PurpleAccent400),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_gemini_copy_only_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.manual_gemini_copy_only_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // =====================================================================
                // STEP (2) - Paste Result & Live Line Check
                // =====================================================================
                Surface(
                    color = Obsidian950,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        when (state.parsedResult.validationStatus) {
                            ManualGeminiValidationStatus.EXACT_MATCH -> EmeraldSuccessDark.copy(alpha = 0.7f)
                            ManualGeminiValidationStatus.MISMATCH -> CrimsonErrorDark.copy(alpha = 0.65f)
                            ManualGeminiValidationStatus.EMPTY -> PurpleBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.manual_gemini_step2_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.weight(1f),
                            )

                            OutlinedButton(
                                onClick = {
                                    val pasted = pasteFromClipboard()
                                    if (!pasted.isNullOrBlank()) {
                                        onPastedTextChange(pasted)
                                    }
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("manual_gemini_paste_clip_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.manual_gemini_paste_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.pastedResponseText,
                            onValueChange = onPastedTextChange,
                            minLines = 5,
                            maxLines = 10,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.manual_gemini_paste_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            trailingIcon = {
                                if (state.pastedResponseText.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onPastedTextChange("") },
                                        modifier = Modifier.testTag("manual_gemini_clear_paste_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear",
                                            tint = Slate400,
                                        )
                                    }
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                cursorColor = Gold400,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_gemini_paste_input"),
                        )

                        // Live Line Verification Status Box
                        val parsed = state.parsedResult
                        val statusBg = when (parsed.validationStatus) {
                            ManualGeminiValidationStatus.EXACT_MATCH -> EmeraldTintDark
                            ManualGeminiValidationStatus.MISMATCH -> CrimsonTintDark
                            ManualGeminiValidationStatus.EMPTY -> PurpleCardElevated
                        }
                        val statusBorder = when (parsed.validationStatus) {
                            ManualGeminiValidationStatus.EXACT_MATCH -> EmeraldSuccessDark.copy(alpha = 0.7f)
                            ManualGeminiValidationStatus.MISMATCH -> CrimsonErrorDark.copy(alpha = 0.7f)
                            ManualGeminiValidationStatus.EMPTY -> PurpleBorder
                        }
                        val statusIcon = when (parsed.validationStatus) {
                            ManualGeminiValidationStatus.EXACT_MATCH -> Icons.Rounded.CheckCircle
                            ManualGeminiValidationStatus.MISMATCH -> Icons.Rounded.WarningAmber
                            ManualGeminiValidationStatus.EMPTY -> Icons.Rounded.AutoAwesome
                        }
                        val statusColor = when (parsed.validationStatus) {
                            ManualGeminiValidationStatus.EXACT_MATCH -> EmeraldSuccessDark
                            ManualGeminiValidationStatus.MISMATCH -> CrimsonErrorDark
                            ManualGeminiValidationStatus.EMPTY -> Slate400
                        }

                        Surface(
                            color = statusBg,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, statusBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_gemini_validation_banner"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        when (parsed.validationStatus) {
                                            ManualGeminiValidationStatus.EXACT_MATCH -> {
                                                val matchBadgeText = if (parsed.hookTitlesOnlyAccepted) {
                                                    stringResource(
                                                        R.string.manual_ai_hook_titles_passed,
                                                        parsed.extractedTitles.size,
                                                    )
                                                } else {
                                                    stringResource(
                                                        R.string.manual_gemini_line_match_badge,
                                                        parsed.actualLineCount,
                                                        parsed.expectedLineCount,
                                                    )
                                                }
                                                Text(
                                                    text = matchBadgeText,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldSuccessDark,
                                                    modifier = Modifier.testTag("manual_gemini_match_count_text"),
                                                )
                                                Text(
                                                    text = stringResource(R.string.manual_gemini_check_passed),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PureWhite,
                                                )
                                            }
                                            ManualGeminiValidationStatus.MISMATCH -> {
                                                Text(
                                                    text = stringResource(
                                                        R.string.manual_gemini_line_mismatch_msg,
                                                        parsed.actualLineCount,
                                                        parsed.expectedLineCount,
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PureWhite,
                                                    modifier = Modifier.testTag("manual_gemini_mismatch_text"),
                                                )
                                                if (parsed.canApplyAutoTimedFallback) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.manual_gemini_auto_timed_hint),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Slate200,
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Button(
                                                        onClick = onAutoTimedContinueClick,
                                                        shape = MaterialTheme.shapes.small,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = EmeraldSuccessDark,
                                                            contentColor = Obsidian950,
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("manual_gemini_auto_timed_btn"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = stringResource(
                                                                R.string.manual_gemini_auto_timed_btn,
                                                                parsed.actualLineCount,
                                                            ),
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                            ManualGeminiValidationStatus.EMPTY -> {
                                                Text(
                                                    text = stringResource(
                                                        R.string.manual_gemini_line_waiting_msg,
                                                        parsed.expectedLineCount,
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Slate200,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Extracted JSON metadata summary pills (up to 3 Hook Titles, Caption, Hashtags)
                                val displayTitles = if (parsed.extractedTitles.isNotEmpty()) {
                                    parsed.extractedTitles
                                } else {
                                    listOfNotNull(parsed.extractedTitle?.takeIf { it.isNotBlank() })
                                }
                                val hasMeta = displayTitles.isNotEmpty() ||
                                    !parsed.extractedCaption.isNullOrBlank() ||
                                    parsed.extractedHashtags.isNotEmpty()
                                if (hasMeta) {
                                    HorizontalDivider(color = PurpleBorder.copy(alpha = 0.6f))
                                    Text(
                                        text = stringResource(R.string.manual_gemini_json_meta_detected),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Gold300,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        displayTitles.forEachIndexed { idx, t ->
                                            val titleLabel = if (displayTitles.size > 1) {
                                                "Hook ${idx + 1}: ${t.take(26)}${if (t.length > 26) "…" else ""}"
                                            } else {
                                                "Title: ${t.take(28)}${if (t.length > 28) "…" else ""}"
                                            }
                                            MetaPreviewPill(label = titleLabel)
                                        }
                                        parsed.extractedCaption?.let { c ->
                                            MetaPreviewPill(label = "Caption: ${c.take(24)}${if (c.length > 24) "…" else ""}")
                                        }
                                        if (parsed.extractedHashtags.isNotEmpty()) {
                                            MetaPreviewPill(label = "${parsed.extractedHashtags.size} Hashtags")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =====================================================================
                // STEP (3) - Chunk Navigation + Continue & Stop Actions
                // =====================================================================
                if (state.chunkModeEnabled && state.totalChunks > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { onSelectChunkIndex(state.currentChunkIndex - 1) },
                            enabled = state.currentChunkIndex > 0,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_prev_chunk_btn"),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_ai_prev_chunk_btn),
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                            )
                        }
                        if (state.currentChunkIndex < state.totalChunks - 1) {
                            Text(
                                text = stringResource(
                                    R.string.processing_current_chunk_badge,
                                    state.currentChunkIndex + 1,
                                    state.totalChunks,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = Gold300,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                val isLastOrSingleChunk = !state.chunkModeEnabled ||
                    state.totalChunks <= 1 ||
                    state.currentChunkIndex >= state.totalChunks - 1
                val continueLabel = when {
                    state.chunkModeEnabled && state.totalChunks > 1 && !isLastOrSingleChunk ->
                        stringResource(
                            R.string.manual_ai_save_chunk_next_btn,
                            state.currentChunkIndex + 2,
                            state.totalChunks,
                        )
                    state.chunkModeEnabled && state.totalChunks > 1 && isLastOrSingleChunk ->
                        stringResource(
                            R.string.manual_ai_all_chunks_done_btn,
                            state.completedChunkCount.coerceAtLeast(1),
                            state.totalChunks,
                        )
                    else -> stringResource(R.string.manual_gemini_continue_btn)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onStopClick,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.2.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_gemini_stop_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = CrimsonErrorDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.processing_stop_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = onContinueClick,
                        enabled = state.parsedResult.isPassed ||
                            (state.chunkModeEnabled && state.completedChunkCount >= state.totalChunks),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                            disabledContainerColor = Gold400.copy(alpha = 0.3f),
                            disabledContentColor = Obsidian950.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_gemini_continue_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = continueLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.manual_gemini_backup_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        }
    }
}

@Composable
private fun MetaPreviewPill(label: String) {
    Surface(
        color = PurpleTintDark,
        shape = CircleShape,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
    ) {
        Text(
            text = "✓ $label",
            style = MaterialTheme.typography.labelSmall,
            color = Gold300,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
