package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ProcessingStage
import com.example.model.RecapUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProcessingSection(
    uiState: RecapUiState,
    modifier: Modifier = Modifier,
    onStopProcessing: () -> Unit = {},
) {
    val isProcessing = uiState is RecapUiState.Processing
    val isSuccess = uiState is RecapUiState.Success

    val rawProgress = when (uiState) {
        is RecapUiState.Processing -> uiState.progress
        is RecapUiState.Success -> 1f
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 320),
        label = "recap_progress",
    )

    val defaultStageText = when (uiState) {
        is RecapUiState.Processing -> stageText(uiState.stage)
        is RecapUiState.Success -> stringResource(R.string.section_processing_done)
        else -> stringResource(R.string.section_processing_idle)
    }
    val subtitle = when (uiState) {
        is RecapUiState.Processing -> uiState.statusDetail?.takeIf { it.isNotBlank() } ?: defaultStageText
        else -> defaultStageText
    }

    val processingState = uiState as? RecapUiState.Processing
    val displayPercent = if (isProcessing) {
        max(1, (animatedProgress * 100f).toInt().coerceIn(0, 100))
    } else if (isSuccess) {
        100
    } else {
        0
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("processing_section"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isProcessing -> Gold500.copy(alpha = 0.65f)
                isSuccess -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = if (isProcessing) 2.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SectionTitleHeader(
                        stepLabel = stringResource(R.string.section_processing_step),
                        title = stringResource(R.string.section_processing_title),
                        subtitle = subtitle,
                    )
                }

                if (isProcessing) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("processing_percent"),
                    ) {
                        CircularProgressIndicator(
                            progress = { animatedProgress.coerceIn(0.04f, 1f) },
                            color = PurpleAccent300,
                            trackColor = PurpleTintDark,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(54.dp),
                        )
                        Text(
                            text = "$displayPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                } else if (isSuccess) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            // Chunk / Segment Progress Banner ("... က အပိုင်းများကို ရေးနေသည်...")
            AnimatedVisibility(visible = isProcessing && processingState != null) {
                if (processingState != null) {
                    val writerName = processingState.writerLabel?.takeIf { it.isNotBlank() } ?: "AI"
                    val safeTotal = processingState.totalChunks.coerceAtLeast(1)
                    val safeCompleted = processingState.completedChunks.coerceIn(0, safeTotal)
                    val safeCurrentDisplay = (processingState.currentChunkIndex + 1).coerceIn(1, safeTotal)

                    Surface(
                        color = Obsidian950,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("processing_chunk_progress_card"),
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
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.processing_writer_running, writerName),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("processing_writer_title"),
                                    )
                                }

                                Surface(
                                    color = PurpleTintDark,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.processing_current_chunk_badge,
                                            safeCurrentDisplay,
                                            safeTotal,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PurpleAccent300,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("processing_current_chunk_badge"),
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = Gold400,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(CircleShape)
                                    .testTag("processing_progress_bar"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.processing_chunk_progress_count,
                                        safeTotal,
                                        safeCompleted,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.testTag("processing_chunk_counter"),
                                )
                                Text(
                                    text = "$displayPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate200,
                                )
                            }

                            if (!processingState.speakerContextSummary.isNullOrBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        color = PurpleTintDark,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                                        modifier = Modifier.testTag("processing_speaker_context_pill"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = Gold400,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.processing_speaker_context_badge,
                                                    processingState.speakerContextSummary,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            // Keep open warning + Stop button row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = CrimsonTintDark.copy(alpha = 0.65f),
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("processing_keep_open_warning"),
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

                                OutlinedButton(
                                    onClick = onStopProcessing,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.2.dp, CrimsonErrorDark.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("processing_stop_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = null,
                                        tint = CrimsonErrorDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.processing_stop_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isSuccess) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .testTag("processing_progress_bar"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val activeStage = processingState?.stage
                ProcessingStage.entries.forEach { stage ->
                    val completed = isSuccess || (activeStage != null && stage.stepNumber < activeStage.stepNumber)
                    val active = isProcessing && activeStage == stage
                    StageRow(
                        label = stageText(stage),
                        active = active,
                        completed = completed,
                    )
                }
            }
        }
    }
}

@Composable
private fun StageRow(
    label: String,
    active: Boolean,
    completed: Boolean,
) {
    val bgColor = when {
        active -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        completed -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            completed -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
            )
            active -> CircularProgressIndicator(
                color = Gold500,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
            else -> Icon(
                imageVector = if (false) Icons.Rounded.HourglassTop else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active || completed) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun stageText(stage: ProcessingStage): String = when (stage) {
    ProcessingStage.EXTRACTING_AUDIO -> stringResource(R.string.stage_extracting)
    ProcessingStage.TRANSCRIBING -> stringResource(R.string.stage_transcribing)
    ProcessingStage.WRITING_BURMESE_SCRIPT -> stringResource(R.string.stage_writing)
    ProcessingStage.BUILDING_SUBTITLES -> stringResource(R.string.stage_subtitles)
}
