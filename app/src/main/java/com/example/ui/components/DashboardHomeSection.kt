package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApiKeyConfigState
import com.example.model.AppLanguage
import com.example.model.DashboardTool
import com.example.model.ProjectDraft
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardHomeSection(
    appLanguage: AppLanguage,
    onToolSelected: (DashboardTool) -> Unit,
    apiKeyState: ApiKeyConfigState = ApiKeyConfigState(),
    onOpenApiKeySettings: () -> Unit = {},
    onOpenTimelineEditor: () -> Unit = {},
    onOpenThumbnailMaker: () -> Unit = {},
    onOpenEpisodeSplitter: () -> Unit = {},
    onOpenViralPreCheck: () -> Unit = {},
    onOpenBatchAutoQueue: () -> Unit = {},
    onOpenVideoSearch: () -> Unit = {},
    onOpenAiPeakCut: () -> Unit = {},
    onOpenTextToVoice: () -> Unit = { onToolSelected(DashboardTool.DUBBING) },
    onOpenManualAi: () -> Unit = {},
    onOpenComicPdfRecap: () -> Unit = {},
    savedDrafts: List<ProjectDraft> = emptyList(),
    onResumeDraft: (ProjectDraft) -> Unit = {},
    onOpenProjectsTab: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val gridTools = listOf(
        DashboardTool.RECAP,
        DashboardTool.RECAP_TO_RECAP,
        DashboardTool.DUBBING,
        DashboardTool.SUBTITLES,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_home_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Section Heading: ဖန်တီးဖို့အဆင်သင့် / Ready to Create
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = if (appLanguage == AppLanguage.MM) {
                        stringResource(R.string.dashboard_ready_title_mm)
                    } else {
                        stringResource(R.string.dashboard_ready_title_en)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    modifier = Modifier.testTag("ready_to_create_title"),
                )
                Text(
                    text = if (appLanguage == AppLanguage.MM) {
                        stringResource(R.string.dashboard_ready_subtitle_mm)
                    } else {
                        stringResource(R.string.dashboard_ready_subtitle_en)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )
            }

            val readyGemini = apiKeyState.readyGeminiSlotCount
            val hasUserKey = readyGemini > 0 || apiKeyState.activeProviderConfigured
            val badgeLabel = if (hasUserKey) {
                if (readyGemini > 0) "Gemini ($readyGemini/7)" else "Gemini • Ready"
            } else {
                stringResource(R.string.builtin_ai_pill_label)
            }
            Surface(
                color = EmeraldTintDark,
                shape = CircleShape,
                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(CircleShape)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenApiKeySettings)
                    .testTag("home_api_key_shortcut_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.ai_provider_title),
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                    )
                }
            }
        }

        val latestDraft = savedDrafts.firstOrNull()
        if (latestDraft != null) {
            HomeResumeDraftCard(
                latestDraft = latestDraft,
                totalDraftCount = savedDrafts.size,
                onResumeDraft = onResumeDraft,
                onOpenProjectsTab = onOpenProjectsTab,
            )
        }

        // Real device hardware GPU encoder & sample-locked 0ms A/V Sync badge for Recap Tools
        val hwGpuLabel = androidx.compose.runtime.remember {
            com.example.data.AvSyncClock.formatFriendlyGpuLabel(
                com.example.data.AvSyncClock.detectHardwareVideoEncoderName()
            )
        }
        Surface(
            color = EmeraldTintDark.copy(alpha = 0.72f),
            shape = CircleShape,
            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.50f)),
            modifier = Modifier
                .align(Alignment.Start)
                .testTag("home_gpu_sync_badge"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = EmeraldSuccessDark,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(R.string.gpu_sync_badge_label, hwGpuLabel),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldSuccessDark,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 2-Column Grid of 6 Core Tools
        gridTools.chunked(2).forEach { rowTools ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowTools.forEach { tool ->
                    DashboardToolCard(
                        tool = tool,
                        appLanguage = appLanguage,
                        onClick = { onToolSelected(tool) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Full-Width Featured Card: Original Video -> Recap (separate from standard Recap & Recap to Recap)
        OriginalToRecapFeaturedCard(
            appLanguage = appLanguage,
            onClick = { onToolSelected(DashboardTool.ORIGINAL_TO_RECAP) },
        )

        // Full-Width Featured Card: သတင်း ဗီဒီယို
        NewsVideoFeaturedCard(
            appLanguage = appLanguage,
            onClick = { onToolSelected(DashboardTool.NEWS_VIDEO) },
        )

        // Quick Tools Hub Grid (အမြန်သုံး ကိရိယာများ — Video Search, Download, AI PeakCut, Splitter, SRT, TTS, Manual AI, Comic/PDF)
        QuickToolsGridSection(
            onOpenVideoSearch = onOpenVideoSearch,
            onOpenDownload = { onToolSelected(DashboardTool.DOWNLOAD) },
            onOpenAiPeakCut = onOpenAiPeakCut,
            onOpenEpisodeSplitter = onOpenEpisodeSplitter,
            onOpenSrtStudio = { onToolSelected(DashboardTool.SRT) },
            onOpenTextToVoice = onOpenTextToVoice,
            onOpenManualAi = onOpenManualAi,
            onOpenComicPdfRecap = onOpenComicPdfRecap,
        )

        // Direct Studio Launcher: Video Timeline Editor
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardElevated,
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenTimelineEditor)
                .testTag("open_timeline_editor_home_button"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PurpleTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoSettings,
                        contentDescription = stringResource(R.string.timeline_editor_title),
                        tint = Gold400,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.timeline_editor_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.timeline_editor_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Direct Studio Launcher: AI Thumbnail & Cover Studio
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardElevated,
            border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenThumbnailMaker)
                .testTag("open_thumbnail_maker_home_button"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.thumbnail_maker_title),
                        tint = Gold400,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.thumbnail_maker_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.thumbnail_maker_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Dedicated Studio Launcher: 2-Hour Episode / Part Splitter (4m, 5m, 7m, 8m)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardElevated,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenEpisodeSplitter)
                .testTag("open_episode_splitter_home_button"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GoldTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = stringResource(R.string.splitter_studio_title),
                            tint = Gold400,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.splitter_studio_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.splitter_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("3m", "5m", "50 Parts", "60 Parts", "Play & Save").forEach { tag ->
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Studio Launcher: Viral Title & Copyright Pre-Check
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardElevated,
            border = BorderStroke(1.2.dp, EmeraldSuccessDark.copy(alpha = 0.58f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenViralPreCheck)
                .testTag("open_viral_precheck_home_button"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                            contentDescription = stringResource(R.string.precheck_studio_title),
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.precheck_studio_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.precheck_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(18.dp),
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("CTR Score", "Copyright Check", "3s Hook", "Fair-Use Bio").forEach { tag ->
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Studio Launcher: Batch Auto-Queue + Background Export (#1)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardElevated,
            border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenBatchAutoQueue)
                .testTag("open_batch_queue_home_button"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PurpleTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = stringResource(R.string.batch_queue_title),
                            tint = Gold400,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.batch_queue_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.batch_queue_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Multi-Video", "Background Service", "Viral Karaoke", "Auto Gallery Save").forEach { tag ->
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardToolCard(
    tool: DashboardTool,
    appLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGoldAccent = tool == DashboardTool.RECAP || tool == DashboardTool.DUBBING || tool == DashboardTool.SRT
    val accentColor = if (isGoldAccent) Gold400 else PurpleAccent300
    val iconContainerColor = if (isGoldAccent) GoldTintDark else PurpleTintDark
    val borderColor = if (isGoldAccent) Gold400.copy(alpha = 0.35f) else PurpleBorder

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(PurpleCardElevated, PurpleCardSurface)
                )
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("tool_card_${tool.id}"),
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
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = toolIcon(tool),
                        contentDescription = tool.title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Slate400.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (appLanguage == AppLanguage.MM) tool.subtitleMm else tool.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NewsVideoFeaturedCard(
    appLanguage: AppLanguage,
    onClick: () -> Unit,
) {
    val tool = DashboardTool.NEWS_VIDEO
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(Gold400.copy(alpha = 0.75f), PurpleAccent400.copy(alpha = 0.75f))
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        PurpleTintDark,
                        PurpleCardElevated,
                        GoldTintDark.copy(alpha = 0.85f),
                    )
                )
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("tool_card_${tool.id}"),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(Gold300, Gold500))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Newspaper,
                    contentDescription = tool.title,
                    tint = Obsidian950,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Surface(
                        color = Gold400.copy(alpha = 0.20f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_featured_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = if (appLanguage == AppLanguage.MM) tool.subtitleMm else tool.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold300.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Obsidian950.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OriginalToRecapFeaturedCard(
    appLanguage: AppLanguage,
    onClick: () -> Unit,
) {
    val tool = DashboardTool.ORIGINAL_TO_RECAP
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(PurpleAccent300.copy(alpha = 0.85f), Gold400.copy(alpha = 0.85f))
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        PurpleCardElevated,
                        PurpleTintDark,
                        GoldTintDark.copy(alpha = 0.65f),
                    )
                )
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("tool_card_${tool.id}"),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(PurpleAccent400, Gold400))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = tool.title,
                    tint = Obsidian950,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    color = Gold400.copy(alpha = 0.20f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = stringResource(R.string.original_to_recap_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (appLanguage == AppLanguage.MM) tool.subtitleMm else tool.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold300.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Obsidian950.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

fun toolIcon(tool: DashboardTool): ImageVector = when (tool) {
    DashboardTool.RECAP -> Icons.Rounded.AutoAwesome
    DashboardTool.RECAP_TO_RECAP -> Icons.Rounded.Autorenew
    DashboardTool.ORIGINAL_TO_RECAP -> Icons.Rounded.Movie
    DashboardTool.DUBBING -> Icons.Rounded.RecordVoiceOver
    DashboardTool.SUBTITLES -> Icons.Rounded.Subtitles
    DashboardTool.SRT -> Icons.Rounded.Description
    DashboardTool.DOWNLOAD -> Icons.Rounded.Download
    DashboardTool.NEWS_VIDEO -> Icons.Rounded.Newspaper
}

private data class QuickToolEntry(
    val id: String,
    val titleRes: Int,
    val descRes: Int,
    val badgeRes: Int,
    val isFreeBadge: Boolean,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val footerRes: Int? = null,
    val onClick: () -> Unit,
)

@Composable
fun QuickToolsGridSection(
    onOpenVideoSearch: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenAiPeakCut: () -> Unit,
    onOpenEpisodeSplitter: () -> Unit,
    onOpenSrtStudio: () -> Unit,
    onOpenTextToVoice: () -> Unit,
    onOpenManualAi: () -> Unit,
    onOpenComicPdfRecap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = listOf(
        QuickToolEntry(
            id = "video_search",
            titleRes = R.string.quick_tool_video_search_title,
            descRes = R.string.quick_tool_video_search_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.AutoAwesome,
            iconTint = PurpleAccent300,
            iconBg = PurpleTintDark,
            footerRes = R.string.quick_tool_video_search_note,
            onClick = onOpenVideoSearch,
        ),
        QuickToolEntry(
            id = "download",
            titleRes = R.string.quick_tool_download_title,
            descRes = R.string.quick_tool_download_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.Download,
            iconTint = Gold400,
            iconBg = GoldTintDark,
            onClick = onOpenDownload,
        ),
        QuickToolEntry(
            id = "ai_peakcut",
            titleRes = R.string.quick_tool_peakcut_title,
            descRes = R.string.quick_tool_peakcut_desc,
            badgeRes = R.string.quick_tool_free_wallet_badge,
            isFreeBadge = false,
            icon = Icons.Rounded.ContentCut,
            iconTint = Gold400,
            iconBg = GoldTintDark,
            onClick = onOpenAiPeakCut,
        ),
        QuickToolEntry(
            id = "splitter",
            titleRes = R.string.quick_tool_splitter_title,
            descRes = R.string.quick_tool_splitter_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.ContentCut,
            iconTint = PurpleAccent300,
            iconBg = PurpleTintDark,
            onClick = onOpenEpisodeSplitter,
        ),
        QuickToolEntry(
            id = "srt_studio",
            titleRes = R.string.quick_tool_srt_title,
            descRes = R.string.quick_tool_srt_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.Description,
            iconTint = EmeraldSuccessDark,
            iconBg = EmeraldTintDark,
            onClick = onOpenSrtStudio,
        ),
        QuickToolEntry(
            id = "text_to_voice",
            titleRes = R.string.quick_tool_tts_title,
            descRes = R.string.quick_tool_tts_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.RecordVoiceOver,
            iconTint = PurpleAccent300,
            iconBg = PurpleTintDark,
            onClick = onOpenTextToVoice,
        ),
        QuickToolEntry(
            id = "manual_ai",
            titleRes = R.string.quick_tool_manual_ai_title,
            descRes = R.string.quick_tool_manual_ai_desc,
            badgeRes = R.string.quick_tool_free_badge,
            isFreeBadge = true,
            icon = Icons.Rounded.AutoAwesome,
            iconTint = EmeraldSuccessDark,
            iconBg = EmeraldTintDark,
            onClick = onOpenManualAi,
        ),
        QuickToolEntry(
            id = "comic_pdf",
            titleRes = R.string.quick_tool_comic_pdf_title,
            descRes = R.string.quick_tool_comic_pdf_desc,
            badgeRes = R.string.quick_tool_free_wallet_badge,
            isFreeBadge = false,
            icon = Icons.Rounded.Movie,
            iconTint = Gold400,
            iconBg = GoldTintDark,
            onClick = onOpenComicPdfRecap,
        ),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_tools_grid_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.quick_tools_section_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )

        entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { item ->
                    QuickToolCard(
                        item = item,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    item: QuickToolEntry,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .minimumInteractiveComponentSize()
            .clickable(onClick = item.onClick)
            .testTag("quick_tool_card_${item.id}"),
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.titleRes),
                        tint = item.iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Surface(
                    color = if (item.isFreeBadge) EmeraldTintDark else PurpleTintDark,
                    shape = CircleShape,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (item.isFreeBadge) EmeraldSuccessDark.copy(alpha = 0.6f) else PurpleAccent400.copy(alpha = 0.6f),
                    ),
                ) {
                    Text(
                        text = stringResource(item.badgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isFreeBadge) EmeraldSuccessDark else Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(item.descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            item.footerRes?.let { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
