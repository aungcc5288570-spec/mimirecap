package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ClonedVoiceEntry
import com.example.model.VoiceBatchStudioState
import com.example.model.VoiceCueGenStatus
import com.example.model.VoiceCueItemState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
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
fun VoiceBatchStudioScreen(
    state: VoiceBatchStudioState,
    onClose: () -> Unit,
    onGenerateAll: () -> Unit,
    onStopGeneration: () -> Unit,
    onGenerateSingleCue: (Int) -> Unit,
    onPlayOrStopCue: (Int) -> Unit,
    onSelectPage: (Int) -> Unit,
    onStartEditCue: (Int) -> Unit,
    onEditDraftChange: (String) -> Unit,
    onSaveCueEdit: () -> Unit,
    onDismissCueEdit: () -> Unit,
    onMergeFinalAudio: () -> Unit,
    onOpenEditor: () -> Unit = {},
    onStartRecordCue: (Int) -> Unit = {},
    onStopRecordCue: (Int) -> Unit = {},
    onSelectClonedVoice: (ClonedVoiceEntry) -> Unit = {},
    onRegenerateAiCuesForNewVoice: () -> Unit = {},
    onSaveMergedAudio: () -> Unit = {},
    onMergeFirstForShare: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current

    val listState = rememberLazyListState()
    LaunchedEffect(state.safeCurrentPage) {
        listState.scrollToItem(0)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = state.progressFraction,
        animationSpec = tween(durationMillis = 280),
        label = "voice_batch_progress",
    )

    if (state.editingCueIndex != null) {
        val targetItem = state.items.firstOrNull { it.index == state.editingCueIndex }
        VoiceBatchEditCueDialog(
            cueNumber = (targetItem?.index ?: state.editingCueIndex) + 1,
            timeRange = targetItem?.timeRangeLabel.orEmpty(),
            draftText = state.editingDraftText,
            onDraftChange = onEditDraftChange,
            onDismiss = onDismissCueEdit,
            onSave = onSaveCueEdit,
        )
    }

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
            .testTag("voice_batch_studio_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header Row matching အသံထုတ်မယ် screenshot
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        .testTag("voice_batch_close_btn"),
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
                        text = if (state.isDubbingMode) {
                            stringResource(R.string.voice_batch_dubbing_title)
                        } else {
                            stringResource(R.string.voice_batch_screen_title)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = state.voiceLabel.ifBlank {
                        state.sourceTitle.ifBlank { stringResource(R.string.voice_batch_screen_subtitle) }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                var showHowToDialog by remember { mutableStateOf(false) }
                if (showHowToDialog) {
                    HowToUseGuideDialog(
                        title = stringResource(R.string.voice_batch_how_to_title),
                        body = stringResource(R.string.voice_batch_how_to_body),
                        onDismiss = { showHowToDialog = false },
                    )
                }
                androidx.compose.material3.IconButton(
                    onClick = { showHowToDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_batch_how_to_use_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = stringResource(R.string.how_to_use_btn),
                        tint = Gold300,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        color = if (state.allCompleted) EmeraldTintDark else PurpleCardElevated,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (state.allCompleted) EmeraldSuccessDark else PurpleBorder,
                        ),
                        modifier = Modifier.testTag("voice_batch_progress_badge"),
                    ) {
                        Text(
                            text = if (state.isDubbingMode) {
                                stringResource(
                                    R.string.voice_batch_dubbing_done_badge,
                                    state.completedCount,
                                    state.totalCount,
                                )
                            } else {
                                stringResource(
                                    R.string.voice_batch_done_badge,
                                    state.completedCount,
                                    state.totalCount,
                                )
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (state.allCompleted) EmeraldSuccessDark else PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    if (state.isDubbingMode) {
                        Text(
                            text = "${state.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.allCompleted) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (state.allCompleted) EmeraldSuccessDark else if (state.isDubbingMode) Gold400 else PurpleAccent400,
                trackColor = PurpleCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .testTag("voice_batch_progress_bar"),
            )

            // Quick Saved Cloned Voices Switcher Strip
            if (state.availableClonedVoices.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.voice_batch_clone_strip_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Gold300,
                        )
                    }
                    val cloneNameCounts = remember(state.availableClonedVoices) {
                        state.availableClonedVoices.groupingBy { it.name.trim() }.eachCount()
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_batch_clone_strip"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = state.availableClonedVoices,
                            key = { "${it.provider.name}_${it.voiceId}" },
                        ) { entry ->
                            val isSelected = entry.voiceId == state.activeVoiceId
                            val hasDuplicateName = (cloneNameCounts[entry.name.trim()] ?: 0) > 1
                            val providerTag = if (entry.provider == com.example.model.NeuralVoiceEngineType.EDGE_TTS) {
                                "Free"
                            } else {
                                "11Labs"
                            }
                            val displayName = if (hasDuplicateName) {
                                "${entry.name} · ${entry.voiceId.takeLast(4)}"
                            } else {
                                entry.name
                            }
                            Surface(
                                color = if (isSelected) Gold400.copy(alpha = 0.22f) else PurpleCardSurface,
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) Gold400 else PurpleBorder,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(enabled = !state.isGeneratingAll) {
                                        onSelectClonedVoice(entry)
                                    }
                                    .testTag("voice_batch_clone_chip_${entry.voiceId.takeLast(8)}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Gold300,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Gold300 else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = providerTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) Gold300.copy(alpha = 0.85f) else Slate400,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = state.voiceChangedNeedsRegen && !state.isGeneratingAll) {
                        Surface(
                            color = Gold400.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_batch_clone_changed_banner"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.voice_batch_clone_changed_banner),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Gold300,
                                )
                                OutlinedButton(
                                    onClick = onRegenerateAiCuesForNewVoice,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Gold400),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_batch_regen_ai_clone_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.voice_batch_regen_ai_for_clone_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Generate All / Stop Button
            if (state.isGeneratingAll) {
                Button(
                    onClick = onStopGeneration,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonTintDark,
                        contentColor = PureWhite,
                    ),
                    border = BorderStroke(1.2.dp, CrimsonErrorDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("voice_batch_stop_all_btn"),
                ) {
                    CircularProgressIndicator(
                        color = Gold400,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    val activeNum = (state.activeGeneratingIndex ?: 0) + 1
                    Text(
                        text = if (state.isDubbingMode) {
                            stringResource(R.string.voice_batch_pause_btn)
                        } else {
                            stringResource(
                                R.string.voice_batch_stop_all_btn,
                                activeNum,
                                state.totalCount.coerceAtLeast(1),
                            )
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                if (state.isDubbingMode && state.activeGeneratingIndex != null) {
                    Surface(
                        color = Gold400.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_batch_active_line_banner"),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.voice_batch_active_line_banner,
                                state.activeGeneratingIndex + 1,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            } else if (state.allCompleted) {
                Button(
                    onClick = onOpenEditor,
                    enabled = !state.isMergingFinalWav,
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
                        .testTag("voice_batch_open_editor_btn"),
                ) {
                    if (state.isMergingFinalWav) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = if (state.isMergingFinalWav) {
                            stringResource(R.string.voice_batch_preparing_editor_btn)
                        } else {
                            stringResource(R.string.voice_batch_open_editor_btn)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Button(
                    onClick = onGenerateAll,
                    enabled = state.items.isNotEmpty() && !state.isMergingFinalWav,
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
                        .testTag("voice_batch_generate_all_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            state.isDubbingMode && state.completedCount == 0 ->
                                stringResource(R.string.voice_batch_auto_generate_btn)
                            state.completedCount > 0 ->
                                stringResource(
                                    R.string.voice_batch_continue_all_btn,
                                    state.totalCount - state.completedCount,
                                )
                            else ->
                                stringResource(R.string.voice_batch_generate_all_btn)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Status / Merge Ready Bar
            AnimatedVisibility(visible = state.hasAnyReady && !state.isGeneratingAll) {
                Surface(
                    color = if (!state.mergedWavPath.isNullOrBlank()) EmeraldTintDark else PurpleCardElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!state.mergedWavPath.isNullOrBlank()) {
                            EmeraldSuccessDark.copy(alpha = 0.7f)
                        } else {
                            Gold400.copy(alpha = 0.55f)
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (!state.mergedWavPath.isNullOrBlank()) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.LibraryMusic
                                },
                                contentDescription = null,
                                tint = if (!state.mergedWavPath.isNullOrBlank()) EmeraldSuccessDark else Gold400,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (!state.mergedWavPath.isNullOrBlank()) {
                                    stringResource(R.string.voice_batch_merged_ready_label)
                                } else {
                                    stringResource(
                                        R.string.voice_batch_merge_hint,
                                        state.completedCount,
                                        state.totalCount,
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.allCompleted && !state.mergedWavPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onGenerateAll,
                                    enabled = !state.isMergingFinalWav,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_batch_regen_all_secondary_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.voice_batch_regen_all_short),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Slate200,
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onMergeFinalAudio,
                                    enabled = !state.isMergingFinalWav,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Gold400),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Obsidian950.copy(alpha = 0.55f),
                                        contentColor = Gold300,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_batch_merge_audio_btn"),
                                ) {
                                    if (state.isMergingFinalWav) {
                                        CircularProgressIndicator(
                                            color = Gold400,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.voice_batch_merge_btn),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                        )
                                    }
                                }
                            }
                        }

                        // Direct Save & Share audio buttons (48.dp touch targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val saveLabel = stringResource(R.string.voice_batch_save_audio_btn)
                            val shareLabel = stringResource(R.string.voice_batch_share_audio_btn)
                            OutlinedButton(
                                onClick = onSaveMergedAudio,
                                enabled = !state.isMergingFinalWav,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Obsidian950.copy(alpha = 0.45f),
                                    contentColor = PureWhite,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_batch_save_audio_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = saveLabel,
                                    tint = Gold300,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = saveLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val sharePath = state.mergedMp3Path
                                        ?.takeIf { File(it).let { f -> f.exists() && f.length() > 128L } }
                                        ?: state.mergedWavPath
                                            ?.takeIf { File(it).let { f -> f.exists() && f.length() > 44L } }
                                    if (sharePath == null) {
                                        onMergeFirstForShare()
                                    } else {
                                        shareMergedVoiceAudioFile(
                                            context = context,
                                            filePath = sharePath,
                                            title = shareLabel,
                                        )
                                    }
                                },
                                enabled = !state.isMergingFinalWav,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Obsidian950.copy(alpha = 0.45f),
                                    contentColor = EmeraldSuccessDark,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_batch_share_audio_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = shareLabel,
                                    tint = EmeraldSuccessDark,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = shareLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldSuccessDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Optional transient error / status banner
            val bannerText = state.errorMessage ?: state.statusMessage
            AnimatedVisibility(visible = !bannerText.isNullOrBlank()) {
                if (!bannerText.isNullOrBlank()) {
                    val isErr = !state.errorMessage.isNullOrBlank()
                    Surface(
                        color = if (isErr) CrimsonTintDark else PurpleTintDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isErr) CrimsonErrorDark.copy(alpha = 0.7f) else PurpleBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Pagination Row < 1 / 17 >
            if (state.totalPages > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = PurpleCardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = state.safeCurrentPage > 1) {
                                onSelectPage(state.safeCurrentPage - 1)
                            }
                            .testTag("voice_batch_prev_page_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous page",
                                tint = if (state.safeCurrentPage > 1) PureWhite else Slate400.copy(alpha = 0.45f),
                            )
                        }
                    }

                    Text(
                        text = "${state.safeCurrentPage} / ${state.totalPages}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(min = 96.dp)
                            .padding(horizontal = 16.dp)
                            .testTag("voice_batch_page_indicator"),
                    )

                    Surface(
                        color = PurpleCardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = state.safeCurrentPage < state.totalPages) {
                                onSelectPage(state.safeCurrentPage + 1)
                            }
                            .testTag("voice_batch_next_page_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next page",
                                tint = if (state.safeCurrentPage < state.totalPages) PureWhite else Slate400.copy(alpha = 0.45f),
                            )
                        }
                    }
                }
            }
        }

        var searchQuery by remember { mutableStateOf("") }
        val normalizedQuery = searchQuery.trim().lowercase()
        val overlappingIndices = remember(state.items) {
            val set = mutableSetOf<Int>()
            for (i in 1 until state.items.size) {
                val prev = state.items[i - 1]
                val curr = state.items[i]
                if (curr.cue.startMs < prev.cue.endMs) {
                    set.add(curr.index)
                }
            }
            set
        }
        val displayedItems = remember(state.items, state.pageItems, normalizedQuery) {
            if (normalizedQuery.isEmpty()) {
                state.pageItems
            } else {
                state.items.filter { item ->
                    val cueNum = "${item.index + 1}"
                    cueNum == normalizedQuery ||
                        cueNum.contains(normalizedQuery) ||
                        item.cue.text.lowercase().contains(normalizedQuery) ||
                        item.timeRangeLabel.lowercase().contains(normalizedQuery)
                }
            }
        }

        // Compact Search / Jump Bar above the cue list
        if (state.items.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.voice_batch_search_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("voice_batch_search_clear_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.voice_batch_search_clear_cd),
                                    tint = Slate400,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PurpleCardSurface,
                        unfocusedContainerColor = PurpleCardSurface.copy(alpha = 0.85f),
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = Gold400,
                    ),
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_batch_search_input"),
                )
            }
        }

        // Scrollable Cue Cards List
        if (state.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = PurpleCardSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = stringResource(R.string.voice_batch_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.voice_batch_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (displayedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.voice_batch_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("voice_batch_search_empty_label"),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("voice_batch_cue_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = displayedItems,
                    key = { it.index },
                ) { item ->
                    val isRecordingThisCue = state.recordingCueIndex == item.index
                    VoiceBatchCueCard(
                        item = item,
                        isDubbingMode = state.isDubbingMode,
                        isPlaying = state.playingCueIndex == item.index,
                        isRecording = isRecordingThisCue,
                        isOverlappingPrev = overlappingIndices.contains(item.index),
                        recordingElapsedSec = if (isRecordingThisCue) state.recordingElapsedSec else 0,
                        isBusyGlobal = (state.isGeneratingAll && state.activeGeneratingIndex != item.index) ||
                            (state.recordingCueIndex != null && !isRecordingThisCue),
                        onEditClick = { onStartEditCue(item.index) },
                        onGenerateClick = { onGenerateSingleCue(item.index) },
                        onPlayOrStopClick = { onPlayOrStopCue(item.index) },
                        onRecordToggleClick = {
                            if (isRecordingThisCue) {
                                onStopRecordCue(item.index)
                            } else {
                                onStartRecordCue(item.index)
                            }
                        },
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceBatchCueCard(
    item: VoiceCueItemState,
    isDubbingMode: Boolean = false,
    isPlaying: Boolean,
    isRecording: Boolean = false,
    isOverlappingPrev: Boolean = false,
    recordingElapsedSec: Int = 0,
    isBusyGlobal: Boolean,
    onEditClick: () -> Unit,
    onGenerateClick: () -> Unit,
    onPlayOrStopClick: () -> Unit,
    onRecordToggleClick: () -> Unit = {},
) {
    val borderColor = when {
        isPlaying -> Gold400
        item.status == VoiceCueGenStatus.GENERATING -> Gold400.copy(alpha = 0.85f)
        item.status == VoiceCueGenStatus.READY -> EmeraldSuccessDark.copy(alpha = 0.55f)
        item.status == VoiceCueGenStatus.ERROR -> CrimsonErrorDark.copy(alpha = 0.7f)
        else -> PurpleBorder
    }

    Surface(
        color = PurpleCardSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_batch_cue_card_${item.index}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Index Pill Badge (green pill showing actual cue number when ready, e.g. 147, 148, 149, 150)
                Surface(
                    color = when (item.status) {
                        VoiceCueGenStatus.READY -> EmeraldTintDark
                        VoiceCueGenStatus.GENERATING -> Gold400.copy(alpha = 0.25f)
                        VoiceCueGenStatus.ERROR -> CrimsonErrorDark
                        VoiceCueGenStatus.IDLE -> PurpleTintDark
                    },
                    shape = CircleShape,
                    border = BorderStroke(
                        width = 1.dp,
                        color = when (item.status) {
                            VoiceCueGenStatus.READY -> EmeraldSuccessDark
                            VoiceCueGenStatus.GENERATING -> Gold400
                            VoiceCueGenStatus.ERROR -> CrimsonErrorDark
                            VoiceCueGenStatus.IDLE -> PurpleBorder
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (item.status == VoiceCueGenStatus.GENERATING) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp),
                            )
                        } else if (item.status == VoiceCueGenStatus.ERROR) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = "${item.index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (item.status == VoiceCueGenStatus.READY) EmeraldSuccessDark else PureWhite,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.timeRangeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate400,
                        )
                        val durMs = item.durationMs
                        if (durMs != null && durMs > 0L) {
                            Text(
                                text = "%.1fs".format(durMs / 1000f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                            )
                        }
                        if (isOverlappingPrev) {
                            Surface(
                                color = Gold400.copy(alpha = 0.16f),
                                shape = CircleShape,
                                border = BorderStroke(0.8.dp, Gold400.copy(alpha = 0.7f)),
                                modifier = Modifier.testTag("voice_batch_overlap_badge_${item.index}"),
                            ) {
                                Text(
                                    text = stringResource(R.string.voice_batch_overlap_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (item.isUserRecorded) {
                            Surface(
                                color = EmeraldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, EmeraldSuccessDark),
                                modifier = Modifier.testTag("voice_batch_mic_badge_${item.index}"),
                            ) {
                                Text(
                                    text = stringResource(R.string.voice_batch_recorded_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccessDark,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = item.cue.text.ifBlank { "—" },
                style = MaterialTheme.typography.bodyLarge,
                color = PureWhite,
                modifier = Modifier.fillMaxWidth(),
            )

            if (!item.errorMessage.isNullOrBlank() && item.status == VoiceCueGenStatus.ERROR) {
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonErrorDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.isReady) {
                    val useGoldListen = isPlaying || isDubbingMode
                    OutlinedButton(
                        onClick = onPlayOrStopClick,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (useGoldListen) Gold400 else EmeraldSuccessDark.copy(alpha = 0.65f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (useGoldListen) Gold400 else Color.Transparent,
                            contentColor = if (useGoldListen) Obsidian950 else PureWhite,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_batch_play_cue_${item.index}"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (useGoldListen) Obsidian950 else PureWhite,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isPlaying) {
                                stringResource(R.string.voice_batch_stop_listen_btn)
                            } else {
                                stringResource(R.string.voice_batch_listen_btn)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (useGoldListen) Obsidian950 else PureWhite,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onEditClick,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Obsidian950.copy(alpha = 0.45f),
                        contentColor = Slate200,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_batch_edit_cue_${item.index}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = Slate200,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.voice_batch_edit_line_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate200,
                    )
                }

                OutlinedButton(
                    onClick = onRecordToggleClick,
                    enabled = !isBusyGlobal && item.status != VoiceCueGenStatus.GENERATING,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isRecording) CrimsonErrorDark else Gold400.copy(alpha = 0.7f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isRecording) CrimsonTintDark else Obsidian950.copy(alpha = 0.45f),
                        contentColor = if (isRecording) PureWhite else Gold300,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_batch_record_cue_${item.index}"),
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) {
                            stringResource(R.string.voice_batch_stop_record_btn, recordingElapsedSec)
                        } else {
                            stringResource(R.string.voice_batch_record_own_btn)
                        },
                        tint = if (isRecording) PureWhite else Gold300,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isRecording) {
                            stringResource(R.string.voice_batch_stop_record_btn, recordingElapsedSec)
                        } else {
                            stringResource(R.string.voice_batch_record_own_btn)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isRecording) PureWhite else Gold300,
                    )
                }

                if (!item.isReady) {
                    OutlinedButton(
                        onClick = onGenerateClick,
                        enabled = item.status != VoiceCueGenStatus.GENERATING && !isBusyGlobal,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = when (item.status) {
                                VoiceCueGenStatus.ERROR -> CrimsonErrorDark
                                else -> PurpleAccent400
                            },
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = when (item.status) {
                                VoiceCueGenStatus.ERROR -> CrimsonTintDark
                                else -> PurpleTintDark
                            },
                            contentColor = PureWhite,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("voice_batch_gen_cue_${item.index}"),
                    ) {
                        Icon(
                            imageVector = if (item.status == VoiceCueGenStatus.ERROR) {
                                Icons.Rounded.Refresh
                            } else {
                                Icons.Rounded.GraphicEq
                            },
                            contentDescription = null,
                            tint = if (item.status == VoiceCueGenStatus.ERROR) PureWhite else Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (item.status) {
                                VoiceCueGenStatus.GENERATING -> if (isDubbingMode) {
                                    stringResource(R.string.voice_batch_line_generating_label)
                                } else {
                                    stringResource(R.string.voice_batch_generating_line_btn)
                                }
                                VoiceCueGenStatus.ERROR -> stringResource(R.string.voice_batch_retry_line_btn)
                                else -> if (isDubbingMode) {
                                    stringResource(R.string.voice_batch_gen_line_dubbing_btn)
                                } else {
                                    stringResource(R.string.voice_batch_gen_line_btn)
                                }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceBatchEditCueDialog(
    cueNumber: Int,
    timeRange: String,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Obsidian900,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.voice_batch_edit_dialog_title, cueNumber),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        if (timeRange.isNotBlank()) {
                            Text(
                                text = timeRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                            )
                        }
                    }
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
                    value = draftText,
                    onValueChange = onDraftChange,
                    minLines = 3,
                    maxLines = 8,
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
                        .testTag("voice_batch_edit_dialog_field"),
                )

                Text(
                    text = stringResource(R.string.voice_batch_edit_dialog_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.channel_preset_cancel_btn), color = PureWhite)
                    }
                    Button(
                        onClick = onSave,
                        enabled = draftText.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("voice_batch_edit_dialog_save_btn"),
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

private fun shareMergedVoiceAudioFile(
    context: Context,
    filePath: String,
    title: String,
) {
    val file = File(filePath)
    if (!file.exists() || file.length() <= 44L) return
    val mimeType = if (file.name.endsWith(".mp3", ignoreCase = true)) "audio/mpeg" else "audio/wav"
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Mini Recap Voice" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, title.ifBlank { "Share Audio" }).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

