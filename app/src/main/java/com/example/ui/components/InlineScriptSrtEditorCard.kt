package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InlineScriptSrtEditorEngine
import com.example.model.AutoDisclaimerConfig
import com.example.model.SrtCue
import com.example.model.TtsPlaybackState
import com.example.ui.theme.CrimsonErrorDark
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
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import java.util.Locale

private const val NUDGE_STEP_MS = 500L

private data class PendingTimestampEdit(
    val cueIndex: Int,
    val isStartBoundary: Boolean,
    val initialFormatted: String,
    val currentStartMs: Long,
    val currentEndMs: Long,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineScriptEditorToolbar(
    isEditMode: Boolean,
    hasEdits: Boolean,
    cueCount: Int,
    onToggleEditMode: () -> Unit,
    onShiftAllCues: (Long) -> Unit,
    onResetEdits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isEditMode) PurpleCardElevated else Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEditMode) Gold400.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_editor_toolbar"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isEditMode) GoldTintDark else PurpleTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.inline_editor_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            if (hasEdits) {
                                Surface(
                                    color = EmeraldTintDark,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                                ) {
                                    Text(
                                        text = stringResource(R.string.inline_editor_edited_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccessDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${stringResource(R.string.inline_editor_subtitle)} • $cueCount cues",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onToggleEditMode,
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = if (isEditMode) {
                        ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = PurpleTintDark,
                            contentColor = Gold300,
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_inline_editor_button"),
                ) {
                    Icon(
                        imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.inline_editor_done_btn else R.string.inline_editor_edit_btn
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            AnimatedVisibility(visible = isEditMode) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.inline_editor_shift_all_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                            fontWeight = FontWeight.SemiBold,
                        )
                        NudgePillButton(
                            label = stringResource(R.string.inline_editor_shift_minus),
                            onClick = { onShiftAllCues(-NUDGE_STEP_MS) },
                            tag = "inline_shift_all_minus",
                        )
                        NudgePillButton(
                            label = stringResource(R.string.inline_editor_shift_plus),
                            onClick = { onShiftAllCues(NUDGE_STEP_MS) },
                            tag = "inline_shift_all_plus",
                        )
                    }

                    if (hasEdits) {
                        OutlinedButton(
                            onClick = onResetEdits,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.65f)),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("inline_reset_edits_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.inline_editor_reset_btn),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonErrorDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InlineScriptSrtEditorList(
    cues: List<SrtCue>,
    ttsState: TtsPlaybackState,
    disclaimerConfig: AutoDisclaimerConfig,
    rewritingCueIndex: Int?,
    isGeminiConfigured: Boolean,
    onUpdateCueText: (Int, String) -> Unit,
    onNudgeCueTiming: (Int, Long, Long) -> Unit,
    onSetExactCueTiming: (Int, Long, Long) -> Unit,
    onInsertCueAfter: (Int) -> Unit,
    onDeleteCue: (Int) -> Unit,
    onSplitCue: (Int) -> Unit,
    onSpeakCue: (String) -> Unit,
    onAiPolishCue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingTimeEdit by remember { mutableStateOf<PendingTimestampEdit?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_editor_container"),
    ) {
        cues.forEachIndexed { index, cue ->
            val isSpeakingCue = ttsState.isSpeaking && ttsState.activeParagraphIndex == index
            val isRewriting = rewritingCueIndex == index
            val durationSec = (cue.endMs - cue.startMs).coerceAtLeast(0L) / 1000.0
            val canSplit = (cue.endMs - cue.startMs) >=
                (InlineScriptSrtEditorEngine.MIN_CUE_DURATION_MS * 2L + InlineScriptSrtEditorEngine.DEFAULT_GAP_MS)

            Surface(
                color = Obsidian950,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = if (isSpeakingCue || isRewriting) 1.5.dp else 1.dp,
                    color = when {
                        isSpeakingCue -> Gold400
                        isRewriting -> PurpleAccent300
                        else -> PurpleBorder
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_cue_card_$index"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header row: Cue badge + duration + quick action icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = if (isSpeakingCue) Gold400 else PurpleTintDark,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = stringResource(R.string.inline_editor_cue_label, cue.index),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSpeakingCue) Obsidian950 else Gold300,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                color = Obsidian900,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Obsidian800),
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.1fs", durationSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate200,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSpeakCue(cue.text) },
                                enabled = cue.text.isNotBlank(),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("inline_cue_speak_$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.inline_editor_speak_cd),
                                    tint = if (cue.text.isNotBlank()) Gold400 else Slate400,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            IconButton(
                                onClick = { onAiPolishCue(index) },
                                enabled = rewritingCueIndex == null,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("inline_cue_ai_polish_$index"),
                            ) {
                                if (isRewriting) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Gold400,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = stringResource(R.string.inline_editor_ai_polish_cd),
                                        tint = if (isGeminiConfigured) PurpleAccent300 else Slate400,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onSplitCue(index) },
                                enabled = canSplit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("inline_cue_split_$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCut,
                                    contentDescription = stringResource(R.string.inline_editor_split_cd),
                                    tint = if (canSplit) Slate200 else Slate400.copy(alpha = 0.45f),
                                    modifier = Modifier.size(17.dp),
                                )
                            }

                            IconButton(
                                onClick = { onInsertCueAfter(index) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("inline_cue_add_$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.inline_editor_add_cd),
                                    tint = EmeraldSuccessDark,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            if (cues.size > 1) {
                                IconButton(
                                    onClick = { onDeleteCue(index) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("inline_cue_delete_$index"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.inline_editor_delete_cd),
                                        tint = CrimsonErrorDark,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // .srt Timing controls row (Start & End with +-0.5s nudges and direct tap-to-edit)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TimingBoundaryControl(
                            label = stringResource(R.string.inline_editor_start_label),
                            formattedTime = InlineScriptSrtEditorEngine.formatEditableTimestamp(cue.startMs),
                            minusTag = "inline_cue_start_minus_$index",
                            chipTag = "inline_cue_start_chip_$index",
                            plusTag = "inline_cue_start_plus_$index",
                            onMinusClick = { onNudgeCueTiming(index, -NUDGE_STEP_MS, 0L) },
                            onPlusClick = { onNudgeCueTiming(index, NUDGE_STEP_MS, 0L) },
                            onChipClick = {
                                pendingTimeEdit = PendingTimestampEdit(
                                    cueIndex = index,
                                    isStartBoundary = true,
                                    initialFormatted = InlineScriptSrtEditorEngine.formatEditableTimestamp(cue.startMs),
                                    currentStartMs = cue.startMs,
                                    currentEndMs = cue.endMs,
                                )
                            },
                        )

                        TimingBoundaryControl(
                            label = stringResource(R.string.inline_editor_end_label),
                            formattedTime = InlineScriptSrtEditorEngine.formatEditableTimestamp(cue.endMs),
                            minusTag = "inline_cue_end_minus_$index",
                            chipTag = "inline_cue_end_chip_$index",
                            plusTag = "inline_cue_end_plus_$index",
                            onMinusClick = { onNudgeCueTiming(index, 0L, -NUDGE_STEP_MS) },
                            onPlusClick = { onNudgeCueTiming(index, 0L, NUDGE_STEP_MS) },
                            onChipClick = {
                                pendingTimeEdit = PendingTimestampEdit(
                                    cueIndex = index,
                                    isStartBoundary = false,
                                    initialFormatted = InlineScriptSrtEditorEngine.formatEditableTimestamp(cue.endMs),
                                    currentStartMs = cue.startMs,
                                    currentEndMs = cue.endMs,
                                )
                            },
                        )
                    }

                    // Inline script & subtitle text field
                    OutlinedTextField(
                        value = cue.text,
                        onValueChange = { updatedText -> onUpdateCueText(index, updatedText) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.inline_editor_text_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = PureWhite),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedContainerColor = Obsidian900,
                            unfocusedContainerColor = Obsidian900,
                            cursorColor = Gold400,
                        ),
                        shape = MaterialTheme.shapes.small,
                        minLines = 2,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inline_cue_text_$index"),
                    )
                }
            }
        }

        if (disclaimerConfig.enabled && disclaimerConfig.text.isNotBlank()) {
            Surface(
                color = PurpleCardElevated.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold500.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_editor_disclaimer_footer"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.inline_editor_disclaimer_note, cues.size + 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                }
            }
        }
    }

    val activeEdit = pendingTimeEdit
    if (activeEdit != null) {
        ExactTimestampDialog(
            initialText = activeEdit.initialFormatted,
            onDismiss = { pendingTimeEdit = null },
            onConfirm = { parsedMs ->
                val newStart = if (activeEdit.isStartBoundary) parsedMs else activeEdit.currentStartMs
                val newEnd = if (activeEdit.isStartBoundary) activeEdit.currentEndMs else parsedMs
                onSetExactCueTiming(activeEdit.cueIndex, newStart, newEnd)
                pendingTimeEdit = null
            },
        )
    }
}

@Composable
private fun TimingBoundaryControl(
    label: String,
    formattedTime: String,
    minusTag: String,
    chipTag: String,
    plusTag: String,
    onMinusClick: () -> Unit,
    onPlusClick: () -> Unit,
    onChipClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            NudgePillButton(
                label = "-0.5s",
                onClick = onMinusClick,
                tag = minusTag,
            )
            Surface(
                color = PurpleTintDark,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onChipClick)
                    .testTag(chipTag),
            ) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
            NudgePillButton(
                label = "+0.5s",
                onClick = onPlusClick,
                tag = plusTag,
            )
        }
    }
}

@Composable
private fun NudgePillButton(
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ExactTimestampDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var input by remember(initialText) { mutableStateOf(initialText) }
    var hasError by remember(initialText) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PurpleCardElevated,
        titleContentColor = PureWhite,
        textContentColor = Slate200,
        title = {
            Text(
                text = stringResource(R.string.inline_editor_time_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.inline_editor_time_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        hasError = false
                    },
                    singleLine = true,
                    isError = hasError,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = Obsidian950,
                        unfocusedContainerColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_time_dialog_input"),
                )
                if (hasError) {
                    Text(
                        text = stringResource(R.string.inline_editor_time_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonErrorDark,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = InlineScriptSrtEditorEngine.parseFlexibleTimestampMs(input)
                    if (parsed == null) {
                        hasError = true
                    } else {
                        onConfirm(parsed)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("inline_time_dialog_confirm"),
            ) {
                Text(
                    text = stringResource(R.string.inline_editor_time_dialog_apply),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("inline_time_dialog_cancel"),
            ) {
                Text(
                    text = stringResource(R.string.inline_editor_time_dialog_cancel),
                    color = Slate200,
                )
            }
        },
    )
}
