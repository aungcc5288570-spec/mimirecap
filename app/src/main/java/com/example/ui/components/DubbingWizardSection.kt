package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BurmeseVoiceProfile
import com.example.model.CanvasAspectRatio
import com.example.model.DubbingActionMode
import com.example.model.DubbingWizardState
import com.example.model.InputMode
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.RecapTargetLanguage
import com.example.model.SelectedVideoInfo
import com.example.model.TtsPlaybackState
import com.example.model.UrlInspectionState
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

@Composable
fun DubbingWizardSection(
    wizardState: DubbingWizardState,
    inputMode: InputMode,
    selectedVideo: SelectedVideoInfo?,
    videoUrl: String,
    isInspectingVideo: Boolean,
    isProcessing: Boolean,
    errorMessage: String?,
    urlInspectionState: UrlInspectionState,
    targetLanguage: RecapTargetLanguage,
    neuralVoiceConfig: NeuralVoiceConfig,
    selectedVoiceProfile: BurmeseVoiceProfile,
    voiceVarietyCastEnabled: Boolean,
    ttsState: TtsPlaybackState,
    onStepChange: (Int) -> Unit,
    onBackHome: () -> Unit,
    onTitleChange: (String) -> Unit,
    onActionModeChange: (DubbingActionMode) -> Unit,
    onPickVideoClick: () -> Unit,
    onClearVideoClick: () -> Unit,
    onToggleLinkSection: () -> Unit,
    onUrlChange: (String) -> Unit,
    onInspectUrlClick: () -> Unit,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit,
    onSelectNeuralEngine: (NeuralVoiceEngineType) -> Unit,
    onSelectVoiceProfile: (BurmeseVoiceProfile) -> Unit,
    onPreviewVoiceSample: (String, NeuralVoicePreset?) -> Unit,
    onStopVoicePreview: () -> Unit,
    onSelectAspectRatio: (CanvasAspectRatio) -> Unit,
    onToggleOneClickBypass: (Boolean) -> Unit,
    onToggleFreezeFrame: (Boolean) -> Unit,
    onSelectFreezeFrameCount: (Int) -> Unit,
    onToggleVoiceVarietyCast: (Boolean) -> Unit,
    onToggleUseOwnAiApp: (Boolean) -> Unit,
    onOpenDirectTextToVoice: () -> Unit,
    onSubmitDubbing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = wizardState.safeStep
    BackHandler {
        if (step > 1) onStepChange(step - 1) else onBackHome()
    }

    val hasValidMedia = when {
        selectedVideo != null -> true
        videoUrl.isNotBlank() && urlInspectionState is UrlInspectionState.Ready -> true
        videoUrl.isNotBlank() && inputMode == InputMode.URL -> true
        else -> false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dubbing_wizard_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top 3-Step Indicator Pills
        DubbingStepIndicatorRow(
            currentStep = step,
            onSelectStep = { target ->
                if (target < step || (target == 2 && hasValidMedia) || target <= 2 && hasValidMedia || step == 3) {
                    onStepChange(target)
                }
            },
        )

        // Main Card Surface
        Surface(
            color = PurpleCardSurface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (step) {
                    1 -> DubbingStepOneContent(
                        wizardState = wizardState,
                        selectedVideo = selectedVideo,
                        videoUrl = videoUrl,
                        isInspectingVideo = isInspectingVideo,
                        isProcessing = isProcessing,
                        urlInspectionState = urlInspectionState,
                        onTitleChange = onTitleChange,
                        onActionModeChange = onActionModeChange,
                        onPickVideoClick = onPickVideoClick,
                        onClearVideoClick = onClearVideoClick,
                        onToggleLinkSection = onToggleLinkSection,
                        onUrlChange = onUrlChange,
                        onInspectUrlClick = onInspectUrlClick,
                        onOpenDirectTextToVoice = onOpenDirectTextToVoice,
                    )
                    2 -> DubbingStepTwoContent(
                        targetLanguage = targetLanguage,
                        isProcessing = isProcessing,
                        onSelectTargetLanguage = onSelectTargetLanguage,
                    )
                    else -> DubbingStepThreeContent(
                        wizardState = wizardState,
                        neuralVoiceConfig = neuralVoiceConfig,
                        selectedVoiceProfile = selectedVoiceProfile,
                        voiceVarietyCastEnabled = voiceVarietyCastEnabled,
                        ttsState = ttsState,
                        isProcessing = isProcessing,
                        onSelectNeuralEngine = onSelectNeuralEngine,
                        onSelectVoiceProfile = onSelectVoiceProfile,
                        onPreviewVoiceSample = onPreviewVoiceSample,
                        onStopVoicePreview = onStopVoicePreview,
                        onSelectAspectRatio = onSelectAspectRatio,
                        onToggleOneClickBypass = onToggleOneClickBypass,
                        onToggleFreezeFrame = onToggleFreezeFrame,
                        onSelectFreezeFrameCount = onSelectFreezeFrameCount,
                        onToggleVoiceVarietyCast = onToggleVoiceVarietyCast,
                        onToggleUseOwnAiApp = onToggleUseOwnAiApp,
                    )
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Surface(
                        color = CrimsonTintDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }
        }

        // Primary CTA Button matching video pill button style
        Button(
            onClick = {
                when (step) {
                    1 -> onStepChange(2)
                    2 -> onStepChange(3)
                    else -> onSubmitDubbing()
                }
            },
            enabled = !isProcessing && (step > 1 || hasValidMedia),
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
                .testTag(
                    when (step) {
                        1 -> "dubbing_step1_next_btn"
                        2 -> "dubbing_step2_next_btn"
                        else -> "dubbing_step3_submit_btn"
                    }
                ),
        ) {
            if (isProcessing && step == 3) {
                CircularProgressIndicator(
                    color = Gold400,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = if (step < 3) {
                    stringResource(R.string.dubbing_next_btn)
                } else {
                    stringResource(R.string.dubbing_start_btn)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        // Secondary Back Link
        TextButton(
            onClick = { if (step > 1) onStepChange(step - 1) else onBackHome() },
            enabled = !isProcessing,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .minimumInteractiveComponentSize()
                .testTag("dubbing_wizard_back_btn"),
        ) {
            Text(
                text = stringResource(R.string.dubbing_back_btn),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Slate200,
            )
        }
    }
}

@Composable
private fun DubbingStepIndicatorRow(
    currentStep: Int,
    onSelectStep: (Int) -> Unit,
) {
    val steps = listOf(
        1 to stringResource(R.string.dubbing_step1_pill),
        2 to stringResource(R.string.dubbing_step2_pill),
        3 to stringResource(R.string.dubbing_step3_pill),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEach { (num, label) ->
            val isActive = num == currentStep
            val isDone = num < currentStep
            Surface(
                color = when {
                    isActive -> PurpleAccent400
                    isDone -> EmeraldTintDark
                    else -> PurpleCardSurface
                },
                shape = CircleShape,
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isActive -> Gold400.copy(alpha = 0.85f)
                        isDone -> EmeraldSuccessDark.copy(alpha = 0.7f)
                        else -> PurpleBorder
                    },
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectStep(num) }
                    .testTag("dubbing_step_pill_$num"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) PureWhite else if (isDone) EmeraldSuccessDark else Slate200,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun DubbingStepOneContent(
    wizardState: DubbingWizardState,
    selectedVideo: SelectedVideoInfo?,
    videoUrl: String,
    isInspectingVideo: Boolean,
    isProcessing: Boolean,
    urlInspectionState: UrlInspectionState,
    onTitleChange: (String) -> Unit,
    onActionModeChange: (DubbingActionMode) -> Unit,
    onPickVideoClick: () -> Unit,
    onClearVideoClick: () -> Unit,
    onToggleLinkSection: () -> Unit,
    onUrlChange: (String) -> Unit,
    onInspectUrlClick: () -> Unit,
    onOpenDirectTextToVoice: () -> Unit,
) {
    var modeMenuExpanded by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.dubbing_step1_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
    )

    // Title Input
    OutlinedTextField(
        value = wizardState.videoTitle,
        onValueChange = onTitleChange,
        singleLine = true,
        enabled = !isProcessing,
        label = { Text(stringResource(R.string.dubbing_title_label), color = Slate200) },
        placeholder = { Text(stringResource(R.string.dubbing_title_placeholder), color = Slate400) },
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
            .testTag("dubbing_title_input"),
    )

    // Action Mode Selector (Real Dubbing / Freeze Frame Dubbing)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.dubbing_action_mode_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate200,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !isProcessing) { modeMenuExpanded = true }
                    .testTag("dubbing_action_mode_dropdown"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = wizardState.actionMode.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = wizardState.actionMode.subtitleMm,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = modeMenuExpanded,
                onDismissRequest = { modeMenuExpanded = false },
                containerColor = Obsidian900,
            ) {
                DubbingActionMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = mode.label,
                                    fontWeight = if (mode == wizardState.actionMode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (mode == wizardState.actionMode) Gold300 else PureWhite,
                                )
                                Text(
                                    text = mode.subtitleMm,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                        },
                        onClick = {
                            onActionModeChange(mode)
                            modeMenuExpanded = false
                        },
                    )
                }
            }
        }
    }

    // Selected Video Summary or Pick Video File button
    if (selectedVideo != null) {
        Surface(
            color = PurpleCardElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedVideo.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${formatDubbingDuration(selectedVideo.durationMs)} • ${formatFileSizeMb(selectedVideo.fileSizeBytes ?: 0L)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                    )
                }
                IconButton(
                    onClick = onClearVideoClick,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear video",
                        tint = Slate200,
                    )
                }
            }
        }
    }

    // Video ဖိုင် ရွေးမယ် Button
    OutlinedButton(
        onClick = onPickVideoClick,
        enabled = !isProcessing && !isInspectingVideo,
        shape = CircleShape,
        border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.8f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PurpleTintDark.copy(alpha = 0.55f),
            contentColor = PureWhite,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .minimumInteractiveComponentSize()
            .testTag("dubbing_pick_video_btn"),
    ) {
        Icon(
            imageVector = Icons.Rounded.VideoLibrary,
            contentDescription = null,
            tint = Gold400,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (selectedVideo != null) {
                stringResource(R.string.dubbing_change_video_btn)
            } else {
                stringResource(R.string.dubbing_pick_video_btn)
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }

    // Keep original video warning when file is picked
    if (selectedVideo != null) {
        Surface(
            color = GoldTintDark.copy(alpha = 0.5f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Gold300,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.upload_keep_original_video_warning),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                )
            }
        }
    }

    // Link ထည့်မယ် Toggle
    OutlinedButton(
        onClick = onToggleLinkSection,
        enabled = !isProcessing,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (wizardState.showLinkSection) Gold400.copy(alpha = 0.7f) else PurpleBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Obsidian950.copy(alpha = 0.55f),
            contentColor = PureWhite,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .testTag("dubbing_link_toggle_btn"),
    ) {
        Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = null,
            tint = Gold400,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.dubbing_add_link_toggle),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }

    AnimatedVisibility(visible = wizardState.showLinkSection) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = videoUrl,
                onValueChange = onUrlChange,
                singleLine = true,
                enabled = !isProcessing,
                label = { Text(stringResource(R.string.dubbing_link_label), color = Slate200) },
                placeholder = { Text(stringResource(R.string.dubbing_link_placeholder), color = Slate400) },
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
                    .testTag("dubbing_link_input"),
            )

            val isChecking = urlInspectionState is UrlInspectionState.Loading
            Button(
                onClick = onInspectUrlClick,
                enabled = videoUrl.isNotBlank() && !isChecking && !isProcessing,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                    disabledContainerColor = PurpleCardElevated,
                    disabledContentColor = Slate400,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("dubbing_check_link_btn"),
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        color = Obsidian950,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dubbing_checking_link_msg),
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.dubbing_check_link_btn),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            when (urlInspectionState) {
                is UrlInspectionState.Ready -> {
                    Surface(
                        color = EmeraldTintDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.dubbing_link_ready_msg),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                            )
                            urlInspectionState.metadata.title.takeIf { it.isNotBlank() }?.let { metaTitle ->
                                Text(
                                    text = metaTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                is UrlInspectionState.Error -> {
                    Text(
                        text = urlInspectionState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonErrorDark,
                    )
                }
                else -> Unit
            }
        }
    }

    // Discreet link to Text -> Voice quick mode
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(
            onClick = onOpenDirectTextToVoice,
            enabled = !isProcessing,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("dubbing_open_direct_tts_link"),
        ) {
            Icon(
                imageVector = Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = PurpleAccent300,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.dubbing_direct_tts_link),
                style = MaterialTheme.typography.labelMedium,
                color = PurpleAccent300,
            )
        }
    }
}

@Composable
private fun DubbingStepTwoContent(
    targetLanguage: RecapTargetLanguage,
    isProcessing: Boolean,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit,
) {
    var langExpanded by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.dubbing_step2_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.dubbing_step2_output_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate200,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = !isProcessing) { langExpanded = true }
                    .testTag("dubbing_language_dropdown"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = targetLanguage.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                    Surface(
                        color = PurpleTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                    ) {
                        Text(
                            text = targetLanguage.code,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            DropdownMenu(
                expanded = langExpanded,
                onDismissRequest = { langExpanded = false },
                containerColor = Obsidian900,
            ) {
                RecapTargetLanguage.entries.forEach { lang ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${lang.label} (${lang.code})",
                                fontWeight = if (lang == targetLanguage) FontWeight.Bold else FontWeight.Normal,
                                color = if (lang == targetLanguage) Gold300 else PureWhite,
                            )
                        },
                        onClick = {
                            onSelectTargetLanguage(lang)
                            langExpanded = false
                        },
                    )
                }
            }
        }
    }

    Surface(
        color = PurpleTintDark.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.dubbing_step2_auto_detect_note),
            style = MaterialTheme.typography.bodySmall,
            color = Slate200,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DubbingStepThreeContent(
    wizardState: DubbingWizardState,
    neuralVoiceConfig: NeuralVoiceConfig,
    selectedVoiceProfile: BurmeseVoiceProfile,
    voiceVarietyCastEnabled: Boolean,
    ttsState: TtsPlaybackState,
    isProcessing: Boolean,
    onSelectNeuralEngine: (NeuralVoiceEngineType) -> Unit,
    onSelectVoiceProfile: (BurmeseVoiceProfile) -> Unit,
    onPreviewVoiceSample: (String, NeuralVoicePreset?) -> Unit,
    onStopVoicePreview: () -> Unit,
    onSelectAspectRatio: (CanvasAspectRatio) -> Unit,
    onToggleOneClickBypass: (Boolean) -> Unit,
    onToggleFreezeFrame: (Boolean) -> Unit,
    onSelectFreezeFrameCount: (Int) -> Unit,
    onToggleVoiceVarietyCast: (Boolean) -> Unit,
    onToggleUseOwnAiApp: (Boolean) -> Unit,
) {
    Text(
        text = stringResource(R.string.dubbing_step3_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
    )

    // Voice Type selector
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.dubbing_voice_type_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate200,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val engines = listOf(
                NeuralVoiceEngineType.EDGE_TTS to stringResource(R.string.dubbing_voice_standard),
                NeuralVoiceEngineType.GEMINI_TTS to stringResource(R.string.dubbing_voice_neural),
                NeuralVoiceEngineType.NARA_MINI to stringResource(R.string.dubbing_voice_nara),
            )
            engines.forEach { (engine, label) ->
                val selected = neuralVoiceConfig.engine == engine
                Surface(
                    color = if (selected) PurpleAccent400 else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isProcessing) { onSelectNeuralEngine(engine) }
                        .testTag("dubbing_voice_engine_${engine.name}"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (selected) PureWhite else Slate200,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    // Voice Profile picker + Sample Preview Button
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BurmeseVoiceProfile.entries.forEach { profile ->
                val selected = profile == selectedVoiceProfile
                Surface(
                    color = if (selected) GoldTintDark else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isProcessing) { onSelectVoiceProfile(profile) }
                        .testTag("dubbing_voice_profile_${profile.name}"),
                ) {
                    Text(
                        text = profile.shortBurmeseName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Gold300 else Slate200,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        val isPlayingSample = ttsState.isSpeaking
        OutlinedButton(
            onClick = {
                if (isPlayingSample) {
                    onStopVoicePreview()
                } else {
                    onPreviewVoiceSample(
                        "မင်္ဂလာပါ၊ ဒီအသံကို Dubbing အတွက် နမူနာ နားထောင်နေတာ ဖြစ်ပါတယ်။",
                        null,
                    )
                }
            },
            shape = CircleShape,
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Obsidian950.copy(alpha = 0.7f),
                contentColor = Gold300,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("dubbing_voice_sample_btn"),
        ) {
            Icon(
                imageVector = if (isPlayingSample) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isPlayingSample) {
                    stringResource(R.string.dubbing_voice_sample_stop_btn)
                } else {
                    stringResource(R.string.dubbing_voice_sample_btn)
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    // Aspect Ratio chips (Original, 16:9, 9:16, 1:1, 4:5)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.dubbing_aspect_ratio_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate200,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CanvasAspectRatio.entries.forEach { ratio ->
                val selected = wizardState.aspectRatio == ratio
                Surface(
                    color = if (selected) PurpleAccent400 else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isProcessing) { onSelectAspectRatio(ratio) }
                        .testTag("dubbing_aspect_${ratio.name}"),
                ) {
                    Text(
                        text = ratio.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) PureWhite else Slate200,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }

    // One-Click Copyright Bypass (Auto)
    DubbingToggleCard(
        icon = Icons.Rounded.Shield,
        title = stringResource(R.string.dubbing_one_click_bypass_title),
        subtitle = stringResource(R.string.dubbing_one_click_bypass_desc),
        checked = wizardState.oneClickCopyrightBypass,
        enabled = !isProcessing,
        onCheckedChange = onToggleOneClickBypass,
        cardTag = "dubbing_one_click_bypass_card",
        switchTag = "dubbing_one_click_bypass_switch",
    )

    // Freeze Frame toggle + segment count picker
    Surface(
        color = if (wizardState.freezeFrameEnabled) PurpleTintDark else Obsidian950.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (wizardState.freezeFrameEnabled) Gold400.copy(alpha = 0.7f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dubbing_freeze_frame_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (wizardState.freezeFrameEnabled) Gold400 else Slate400,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dubbing_freeze_frame_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.dubbing_freeze_frame_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200,
                    )
                }
                Switch(
                    checked = wizardState.freezeFrameEnabled,
                    onCheckedChange = onToggleFreezeFrame,
                    enabled = !isProcessing,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                    ),
                    modifier = Modifier.testTag("dubbing_freeze_frame_switch"),
                )
            }

            AnimatedVisibility(visible = wizardState.freezeFrameEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.dubbing_freeze_count_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DubbingWizardState.FREEZE_FRAME_COUNT_OPTIONS.forEach { count ->
                            val selected = wizardState.freezeFrameSegmentCount == count
                            Surface(
                                color = if (selected) Gold400 else Obsidian950,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !isProcessing) { onSelectFreezeFrameCount(count) }
                                    .testTag("dubbing_freeze_count_$count"),
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Obsidian950 else PureWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Voice Style: Single vs Multi-Character Cast
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.dubbing_voice_style_label),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Slate200,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                false to stringResource(R.string.dubbing_voice_single_style),
                true to stringResource(R.string.dubbing_voice_multi_style),
            ).forEach { (isMulti, label) ->
                val selected = voiceVarietyCastEnabled == isMulti
                Surface(
                    color = if (selected) PurpleAccent400 else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isProcessing) { onToggleVoiceVarietyCast(isMulti) }
                        .testTag(if (isMulti) "dubbing_style_multi" else "dubbing_style_single"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) PureWhite else Slate200,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    // ကိုယ်ပိုင် AI App နဲ့ ပြန်တောင်းမယ် (Manual AI Dubbing toggle)
    DubbingToggleCard(
        icon = Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.dubbing_manual_ai_toggle_title),
        subtitle = stringResource(R.string.dubbing_manual_ai_toggle_desc),
        checked = wizardState.useOwnAiApp,
        enabled = !isProcessing,
        onCheckedChange = onToggleUseOwnAiApp,
        cardTag = "dubbing_manual_ai_card",
        switchTag = "dubbing_manual_ai_switch",
    )
}

@Composable
private fun DubbingToggleCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    cardTag: String,
    switchTag: String,
) {
    Surface(
        color = if (checked) EmeraldTintDark.copy(alpha = 0.72f) else Obsidian950.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) EmeraldSuccessDark.copy(alpha = 0.75f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) EmeraldSuccessDark else Slate400,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = EmeraldSuccessDark,
                ),
                modifier = Modifier.testTag(switchTag),
            )
        }
    }
}

private fun formatDubbingDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun formatFileSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 100.0) "%.0f MB".format(mb) else "%.1f MB".format(mb)
}
