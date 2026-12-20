package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ExternalWebAiTarget
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiValidationStatus
import com.example.model.ManualGeminiWorkflowState
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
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

@Composable
fun ManualAiStudioScreen(
    state: ManualGeminiWorkflowState,
    onClose: () -> Unit,
    onSelectPromptPreset: (ManualAiPromptPreset) -> Unit,
    onStandaloneTopicChange: (String) -> Unit,
    onCharacterGlossaryChange: (String) -> Unit,
    onSelectChunkIndex: (Int) -> Unit,
    onCopyMarked: (Boolean) -> Unit,
    onPastedResponseChange: (String) -> Unit,
    onContinueClick: () -> Unit,
    onAutoTimedContinueClick: () -> Unit,
    onConfirmFinalClick: (openVoiceStudio: Boolean) -> Unit = { _ -> onContinueClick() },
    onReviewSavedPartsClick: () -> Unit = { onSelectChunkIndex(0) },
    onDismissDubbingReadyBanner: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showEditModal by remember { mutableStateOf(false) }
    var showGlossaryBox by rememberSaveable { mutableStateOf(state.characterGlossaryNotes.isNotBlank()) }

    val openTargetAppOrWeb: (ExternalWebAiTarget) -> Unit = { target ->
        val payload = state.copyPayloadText
        if (payload.isNotBlank()) {
            clipboardManager.setText(AnnotatedString(payload))
        }
        onCopyMarked(true)
        val pkgName = when (target) {
            ExternalWebAiTarget.CHATGPT -> "com.openai.chatgpt"
            ExternalWebAiTarget.GEMINI -> "com.google.android.apps.bard"
            ExternalWebAiTarget.WEB_AI -> null
        }
        val appLaunchIntent = pkgName?.let { pkg ->
            runCatching { context.packageManager.getLaunchIntentForPackage(pkg) }.getOrNull()
        }?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }

        val launchedNative = appLaunchIntent != null && runCatching {
            context.startActivity(appLaunchIntent)
        }.isSuccess

        if (!launchedNative) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(target.webUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    if (showEditModal) {
        ManualAiEditResponseDialog(
            text = state.pastedResponseText,
            onDismiss = { showEditModal = false },
            onSave = { updated ->
                onPastedResponseChange(updated)
                showEditModal = false
            },
        )
    }

    val totalChunks = state.totalChunks.coerceAtLeast(1)
    val currentChunkDisplay = (state.currentChunkIndex + 1).coerceIn(1, totalChunks)
    val parsed = state.parsedResult
    val canContinue = parsed.isPassed || parsed.canApplyAutoTimedFallback

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .testTag("manual_ai_studio_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header matching Screenshot 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = PurpleTintDark,
                shape = CircleShape,
                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.6f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onClose)
                    .testTag("manual_ai_close_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.manual_ai_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.manual_ai_screen_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            var showHowToDialog by remember { mutableStateOf(false) }
            if (showHowToDialog) {
                HowToUseGuideDialog(
                    title = stringResource(R.string.manual_ai_how_to_title),
                    body = stringResource(R.string.manual_ai_how_to_body),
                    onDismiss = { showHowToDialog = false },
                )
            }
            HowToUseGuideButton(
                onClick = { showHowToDialog = true },
                testTag = "manual_ai_how_to_use_btn",
            )
            if (state.isAllPartsCompletedReview) {
                ManualAiAllPartsCompletedCard(
                    totalParts = totalChunks,
                    lineCount = state.pendingConfirmedLines.size.coerceAtLeast(state.completedChunkResponses.values.sumOf { it.size }),
                    isDubbingMode = state.isDubbingMode,
                    onConfirmContinue = { onConfirmFinalClick(state.isDubbingMode) },
                    onConfirmAndOpenVoiceStudio = { onConfirmFinalClick(true) },
                    onReviewSavedParts = onReviewSavedPartsClick,
                )
            } else {
            if (state.isDubbingMode && state.showDubbingReadyBanner && !state.isPreparingTranscript) {
                Surface(
                    color = EmeraldTintDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_ai_dubbing_ready_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(R.string.manual_ai_dubbing_ready_banner),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        Button(
                            onClick = onDismissDubbingReadyBanner,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_dubbing_ready_cta"),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_ai_dubbing_paste_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            // Part indicator & subtitle
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.manual_ai_part_ratio, currentChunkDisplay, totalChunks),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Gold400,
                    modifier = Modifier.testTag("manual_ai_part_ratio_text"),
                )
                Text(
                    text = stringResource(R.string.manual_ai_part_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate200,
                )
            }

            // Prompt Preset Chips (Recap / Translate / Subtitles / 3 Hook Titles)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ManualAiPromptPreset.entries.forEach { preset ->
                    val selected = state.selectedPromptPreset == preset
                    Surface(
                        color = if (selected) PurpleAccent400 else PurpleCardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPromptPreset(preset) }
                            .testTag("manual_ai_preset_${preset.name}"),
                    ) {
                        Text(
                            text = preset.labelMm,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) PureWhite else Slate200,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            if (state.isPreparingTranscript) {
                Surface(
                    color = PurpleCardElevated,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = state.prepareStatusMessage ?: stringResource(R.string.manual_gemini_preparing),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                        )
                    }
                }
            }

            // Step 1 Card: Copy & Open ChatGPT / Gemini
            Surface(
                color = PurpleCardSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_ai_step1_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(PurpleAccent400),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "1",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        Text(
                            text = stringResource(R.string.manual_ai_step1_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }

                    // If launched directly without loaded video/SRT, provide topic/script box cleanly
                    if (state.sourceLines.isEmpty() && !state.isPreparingTranscript) {
                        OutlinedTextField(
                            value = state.standaloneTopicInput,
                            onValueChange = onStandaloneTopicChange,
                            label = {
                                Text(
                                    text = stringResource(R.string.manual_ai_topic_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300,
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.manual_ai_topic_placeholder),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_ai_topic_input"),
                        )
                    }

                    Button(
                        onClick = {
                            if (state.copyPayloadText.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(state.copyPayloadText))
                                onCopyMarked(false)
                            }
                        },
                        enabled = state.copyPayloadText.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurpleAccent400,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_ai_step1_copy_btn"),
                    ) {
                        Icon(
                            imageVector = if (state.hasCopiedToGemini) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.manual_ai_step1_copy_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { openTargetAppOrWeb(ExternalWebAiTarget.CHATGPT) },
                            enabled = state.copyPayloadText.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_open_chatgpt_btn"),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_ai_open_chatgpt_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                            )
                        }
                        TextButton(
                            onClick = { openTargetAppOrWeb(ExternalWebAiTarget.GEMINI) },
                            enabled = state.copyPayloadText.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_open_gemini_btn"),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_ai_open_gemini_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }

            // Step 2 Card: Paste AI Response + View/Edit + Clear
            Surface(
                color = PurpleCardSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        parsed.isPassed -> EmeraldSuccessDark.copy(alpha = 0.75f)
                        parsed.actualLineCount > 0 -> Gold400.copy(alpha = 0.75f)
                        else -> PurpleBorder
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_ai_step2_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(PurpleAccent400),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "2",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        Text(
                            text = stringResource(R.string.manual_ai_step2_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }

                    val statusMessage = when {
                        state.pastedResponseText.isBlank() -> stringResource(R.string.manual_ai_step2_empty_hint)
                        parsed.isPassed && parsed.hookTitlesOnlyAccepted ->
                            stringResource(R.string.manual_ai_hook_titles_passed, parsed.extractedTitles.size)
                        parsed.isPassed ->
                            stringResource(R.string.manual_gemini_line_match_badge, parsed.actualLineCount, parsed.expectedLineCount.coerceAtLeast(parsed.actualLineCount))
                        parsed.canApplyAutoTimedFallback ->
                            stringResource(R.string.manual_gemini_line_mismatch_msg, parsed.actualLineCount, parsed.expectedLineCount)
                        else -> state.pastedResponseText.take(140)
                    }

                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            parsed.isPassed -> EmeraldSuccessDark
                            parsed.canApplyAutoTimedFallback -> Gold300
                            else -> Slate400
                        },
                        modifier = Modifier.testTag("manual_ai_step2_status"),
                    )

                    if (state.pastedResponseText.isNotBlank()) {
                        Surface(
                            color = Obsidian950,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEditModal = true },
                        ) {
                            Text(
                                text = state.pastedResponseText.trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty()
                            if (clipText.isNotBlank()) {
                                onPastedResponseChange(clipText)
                            } else {
                                showEditModal = true
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Obsidian950.copy(alpha = 0.6f),
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_ai_step2_paste_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.manual_ai_step2_paste_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showEditModal = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Obsidian950.copy(alpha = 0.55f),
                                contentColor = PureWhite,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_edit_text_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.manual_ai_edit_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }

                        OutlinedButton(
                            onClick = { onPastedResponseChange("") },
                            enabled = state.pastedResponseText.isNotEmpty(),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Obsidian950.copy(alpha = 0.55f),
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("manual_ai_clear_text_btn"),
                        ) {
                            Text(
                                text = stringResource(R.string.manual_ai_clear_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (state.pastedResponseText.isNotEmpty()) PureWhite else Slate400,
                            )
                        }
                    }
                }
            }

            // Step 3 Primary CTA: Save & Continue
            Button(
                onClick = {
                    if (parsed.isPassed) {
                        onContinueClick()
                    } else if (parsed.canApplyAutoTimedFallback) {
                        onAutoTimedContinueClick()
                    }
                },
                enabled = canContinue,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurpleAccent400,
                    contentColor = PureWhite,
                    disabledContainerColor = PurpleCardSurface,
                    disabledContentColor = Slate400,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("manual_ai_step3_save_continue_btn"),
            ) {
                Text(
                    text = stringResource(R.string.manual_ai_step3_continue_btn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Prev / Next Part Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onSelectChunkIndex(state.currentChunkIndex - 1) },
                    enabled = state.currentChunkIndex > 0,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleCardSurface.copy(alpha = 0.65f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_ai_prev_part_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.manual_ai_prev_part_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.currentChunkIndex > 0) PureWhite else Slate400,
                    )
                }

                OutlinedButton(
                    onClick = { onSelectChunkIndex(state.currentChunkIndex + 1) },
                    enabled = state.currentChunkIndex < totalChunks - 1,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleCardSurface.copy(alpha = 0.65f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_ai_next_part_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.manual_ai_next_part_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.currentChunkIndex < totalChunks - 1) PureWhite else Slate400,
                    )
                }
            }

            // Collapsible Character Names / Extra Notes Glossary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { showGlossaryBox = !showGlossaryBox }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("manual_ai_glossary_toggle"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.manual_ai_character_glossary_toggle),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate200,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (showGlossaryBox) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = Slate400,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(visible = showGlossaryBox) {
                Surface(
                    color = PurpleCardSurface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.characterGlossaryNotes,
                            onValueChange = onCharacterGlossaryChange,
                            label = {
                                Text(
                                    text = stringResource(R.string.manual_ai_character_glossary_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300,
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.manual_ai_character_glossary_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_ai_character_glossary_input"),
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ManualAiAllPartsCompletedCard(
    totalParts: Int,
    lineCount: Int,
    isDubbingMode: Boolean = false,
    onConfirmContinue: () -> Unit,
    onConfirmAndOpenVoiceStudio: () -> Unit,
    onReviewSavedParts: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("manual_ai_all_done_view"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            color = PurpleCardSurface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PurpleAccent400),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.manual_ai_all_done_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Text(
                    text = stringResource(R.string.manual_ai_all_done_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate200,
                )

                Surface(
                    color = EmeraldTintDark,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = stringResource(R.string.manual_ai_all_done_summary, totalParts.coerceAtLeast(1), lineCount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Button(
            onClick = onConfirmContinue,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = PurpleAccent400,
                contentColor = PureWhite,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .testTag("manual_ai_all_done_confirm_btn"),
        ) {
            Text(
                text = stringResource(R.string.manual_ai_all_done_confirm_btn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        OutlinedButton(
            onClick = onConfirmAndOpenVoiceStudio,
            shape = CircleShape,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PurpleCardElevated.copy(alpha = 0.85f),
                contentColor = Gold300,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("manual_ai_all_done_voice_btn"),
        ) {
            Text(
                text = stringResource(R.string.manual_ai_all_done_voice_btn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )
        }

        OutlinedButton(
            onClick = onReviewSavedParts,
            shape = CircleShape,
            border = BorderStroke(1.dp, PurpleBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = PurpleCardSurface.copy(alpha = 0.65f),
                contentColor = PureWhite,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("manual_ai_all_done_review_btn"),
        ) {
            Text(
                text = stringResource(R.string.manual_ai_all_done_review_btn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = PureWhite,
            )
        }
    }
}

@Composable
private fun ManualAiEditResponseDialog(
    text: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember(text) { mutableStateOf(text) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Obsidian900,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp),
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
                    Text(
                        text = stringResource(R.string.manual_ai_edit_modal_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Slate400,
                        )
                    }
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.manual_gemini_paste_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    },
                    minLines = 8,
                    maxLines = 14,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedContainerColor = Obsidian950,
                        unfocusedContainerColor = Obsidian950,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_ai_edit_modal_field"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.channel_preset_cancel_btn), color = PureWhite)
                    }
                    Button(
                        onClick = { onSave(draft) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_ai_edit_modal_save_btn"),
                    ) {
                        Text(
                            text = stringResource(R.string.manual_ai_edit_modal_save),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
