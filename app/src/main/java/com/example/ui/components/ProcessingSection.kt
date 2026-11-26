package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ProcessingStage
import com.example.model.RecapUiState
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500

@Composable
fun ProcessingSection(
    uiState: RecapUiState,
    modifier: Modifier = Modifier,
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
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold500,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("processing_percent"),
                    )
                } else if (isSuccess) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            if (isProcessing || isSuccess) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = if (isSuccess) MaterialTheme.colorScheme.tertiary else Gold400,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .testTag("processing_progress_bar"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val activeStage = (uiState as? RecapUiState.Processing)?.stage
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
