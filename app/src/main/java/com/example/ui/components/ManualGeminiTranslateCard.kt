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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualGeminiTranslateCard(
    state: ManualGeminiWorkflowState,
    onCopyAndMark: (openedExternal: Boolean) -> Unit,
    onPastedTextChange: (String) -> Unit,
    onContinueClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    fun copyToClipboard(payload: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Mini Recap Gemini Prompt", payload))
    }

    fun openGeminiExternal(): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ManualGeminiTranslateEngine.GEMINI_WEB_URL)).apply {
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
                                    text = "${state.sourceLines.size} lines",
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

                        // Preview of transcript lines (timestamps/line numbers preserved)
                        Surface(
                            color = Obsidian900,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp, max = 148.dp)
                                .testTag("manual_gemini_transcript_preview"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                state.sourceLines.take(25).forEach { line ->
                                    val prefix = if (!line.timestampLabel.isNullOrBlank()) {
                                        "${line.lineNumber}. [${line.timestampLabel}] "
                                    } else {
                                        "${line.lineNumber}. "
                                    }
                                    Text(
                                        text = "$prefix${line.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (state.sourceLines.size > 25) {
                                    Text(
                                        text = "… (+${state.sourceLines.size - 25} more lines included in Copy payload)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PurpleAccent300,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = {
                                    copyToClipboard(state.copyPayloadText)
                                    val opened = openGeminiExternal()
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
                                    text = stringResource(R.string.manual_gemini_copy_and_open_btn),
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
                                                Text(
                                                    text = stringResource(
                                                        R.string.manual_gemini_line_match_badge,
                                                        parsed.actualLineCount,
                                                        parsed.expectedLineCount,
                                                    ),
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

                                // Extracted JSON metadata summary pills (Title, Caption, Hashtags)
                                val hasMeta = !parsed.extractedTitle.isNullOrBlank() ||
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
                                        parsed.extractedTitle?.let { t ->
                                            MetaPreviewPill(label = "Title: ${t.take(28)}${if (t.length > 28) "…" else ""}")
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
                // STEP (3) - Continue & Stop Actions
                // =====================================================================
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
                            text = stringResource(R.string.manual_gemini_stop_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = onContinueClick,
                        enabled = state.parsedResult.isPassed,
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
                            text = stringResource(R.string.manual_gemini_continue_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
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
