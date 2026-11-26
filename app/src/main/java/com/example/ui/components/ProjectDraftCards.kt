package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SrtFormatter
import com.example.model.ImportedSrtDocument
import com.example.model.ProjectDraft
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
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
import java.text.DateFormat
import java.util.Date

@Composable
fun ExternalSrtImportBar(
    importedSrt: ImportedSrtDocument?,
    enabled: Boolean,
    onPickSrtFile: () -> Unit,
    onOpenInStudio: () -> Unit,
    onTranslateSrt: () -> Unit,
    onClearSrt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (importedSrt == null) {
        Surface(
            color = Obsidian900,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = modifier
                .fillMaxWidth()
                .testTag("external_srt_import_bar"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PurpleTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.import_srt_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.import_srt_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onPickSrtFile,
                    enabled = enabled,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pick_external_srt_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = ".srt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }
        }
    } else {
        Surface(
            color = PurpleCardElevated,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.65f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("imported_srt_preview_card"),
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
                        Surface(
                            color = EmeraldTintDark,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = stringResource(R.string.imported_srt_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.imported_srt_stats,
                                    importedSrt.cues.size,
                                    SrtFormatter.formatDurationReadable(importedSrt.totalDurationMs),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onClearSrt,
                        enabled = enabled,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_imported_srt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.imported_srt_clear_cd),
                            tint = Slate400,
                        )
                    }
                }

                Text(
                    text = importedSrt.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val previewSnippet = importedSrt.cues.take(2).joinToString("  •  ") { it.text }
                if (previewSnippet.isNotBlank()) {
                    Text(
                        text = previewSnippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenInStudio,
                        enabled = enabled,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_imported_srt_studio_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.imported_srt_open_studio_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onTranslateSrt,
                        enabled = enabled,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleAccent400),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("translate_imported_srt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.imported_srt_translate_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeResumeDraftCard(
    latestDraft: ProjectDraft,
    totalDraftCount: Int,
    onResumeDraft: (ProjectDraft) -> Unit,
    onOpenProjectsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = androidx.compose.ui.graphics.Color.Transparent,
        border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(GoldTintDark, PurpleCardElevated, PurpleTintDark)
                )
            )
            .testTag("home_resume_draft_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.draft_resume_banner_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }

                if (totalDraftCount > 1) {
                    TextButton(
                        onClick = onOpenProjectsTab,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = "All ($totalDraftCount)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent300,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = latestDraft.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${latestDraft.tool.title} • ${latestDraft.targetLanguage.code}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PurpleAccent300,
                        )
                        val statusLabel = if (latestDraft.isCompletedRecap) {
                            stringResource(R.string.draft_status_completed, latestDraft.cueCount)
                        } else {
                            stringResource(R.string.draft_status_in_progress, latestDraft.inputMode.name)
                        }
                        Text(
                            text = "• $statusLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                    }
                }

                Button(
                    onClick = { onResumeDraft(latestDraft) },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_resume_latest_draft_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.draft_resume_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectDraftsSection(
    drafts: List<ProjectDraft>,
    onResumeDraft: (ProjectDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("project_drafts_section"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.drafts_section_title, drafts.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.drafts_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            if (drafts.isEmpty()) {
                Surface(
                    color = Obsidian900,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.drafts_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        Text(
                            text = stringResource(R.string.drafts_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
            } else {
                drafts.forEach { draft ->
                    val timeLabel = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(draft.updatedAtMillis))
                    Surface(
                        color = PurpleCardElevated,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            if (draft.isCompletedRecap) Gold400.copy(alpha = 0.45f) else PurpleBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_draft_card_${draft.draftId}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = draft.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteDraft(draft.draftId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_draft_${draft.draftId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.draft_delete_cd),
                                        tint = CrimsonErrorDark,
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DraftMetaChip(text = draft.tool.title, isGold = false)
                                DraftMetaChip(text = draft.targetLanguage.code, isGold = false)
                                val statusText = if (draft.isCompletedRecap) {
                                    stringResource(R.string.draft_status_completed, draft.cueCount)
                                } else {
                                    stringResource(R.string.draft_status_in_progress, draft.inputMode.name)
                                }
                                DraftMetaChip(text = statusText, isGold = draft.isCompletedRecap)
                                if (draft.socialKit != null) {
                                    DraftMetaChip(text = "Social Kit", isGold = true)
                                }
                            }

                            Text(
                                text = draft.previewSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            Button(
                                onClick = { onResumeDraft(draft) },
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("resume_draft_${draft.draftId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.draft_resume_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraftMetaChip(
    text: String,
    isGold: Boolean,
) {
    Surface(
        color = if (isGold) GoldTintDark else Obsidian900,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (isGold) Gold500.copy(alpha = 0.55f) else PurpleBorder),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isGold) FontWeight.Bold else FontWeight.Medium,
            color = if (isGold) Gold300 else PurpleAccent300,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
