package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FairUseCheckStatus
import com.example.model.FairUseCopyTab
import com.example.model.FairUsePlatformTarget
import com.example.model.SmartFairUseConfig
import com.example.model.SmartFairUseReport
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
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
fun SmartFairUseCard(
    config: SmartFairUseConfig,
    report: SmartFairUseReport,
    onSelectPlatform: (FairUsePlatformTarget) -> Unit,
    onWorkTitleChange: (String) -> Unit,
    onCreatorChange: (String) -> Unit,
    onAutoFixClick: () -> Unit,
    onApplyVideoCardDisclaimer: (String) -> Unit,
    onCopyLegalText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedDetails by rememberSaveable { mutableStateOf(true) }
    var selectedCopyTab by rememberSaveable { mutableStateOf(FairUseCopyTab.ON_VIDEO_CARD) }

    val scoreColor = when {
        report.overallScore >= 80 -> EmeraldSuccessDark
        report.overallScore >= 55 -> Gold400
        else -> CrimsonErrorDark
    }
    val scoreTint = when {
        report.overallScore >= 80 -> EmeraldTintDark
        report.overallScore >= 55 -> GoldTintDark
        else -> CrimsonTintDark
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_fair_use_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Title + Live Fair Use Score Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { expandedDetails = !expandedDetails }
                    .minimumInteractiveComponentSize(),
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(scoreTint)
                            .border(1.dp, scoreColor.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Balance,
                            contentDescription = null,
                            tint = scoreColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.fairuse_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = report.riskTierLabelMm,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scoreColor,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = scoreTint,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "${report.overallScore}/100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("smart_fair_use_score_badge"),
                        )
                    }
                    Icon(
                        imageVector = if (expandedDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = Slate400,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (report.overallScore / 100f).coerceIn(0f, 1f) },
                color = scoreColor,
                trackColor = Obsidian800,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )

            // Platform Target Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.fairuse_platform_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FairUsePlatformTarget.entries.forEach { target ->
                        val active = target == config.platform
                        Surface(
                            color = if (active) GoldTintDark else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectPlatform(target) }
                                .testTag("fairuse_platform_${target.name}"),
                        ) {
                            Text(
                                text = "${target.label} (${target.maxSafeClipSeconds}s)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Gold300 else Slate200,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // 1-Tap Auto-Fix CTA
            Button(
                onClick = onAutoFixClick,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (report.canAutoFix) Gold400 else EmeraldTintDark,
                    contentColor = if (report.canAutoFix) Obsidian950 else EmeraldSuccessDark,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("smart_fair_use_autofix_button"),
            ) {
                Icon(
                    imageVector = if (report.canAutoFix) Icons.Rounded.AutoFixHigh else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (report.canAutoFix) {
                        stringResource(R.string.fairuse_autofix_btn)
                    } else {
                        "${stringResource(R.string.fairuse_optimized_badge)} (${report.overallScore}/100)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            AnimatedVisibility(visible = expandedDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 5-Point Compliance Audit Checklist
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        report.criteria.forEach { item ->
                            val (statusIcon, statusColor, statusBg) = when (item.status) {
                                FairUseCheckStatus.PASS -> Triple(Icons.Rounded.CheckCircle, EmeraldSuccessDark, EmeraldTintDark)
                                FairUseCheckStatus.WARNING -> Triple(Icons.Rounded.WarningAmber, Gold400, GoldTintDark)
                                FairUseCheckStatus.RISK -> Triple(Icons.Rounded.ErrorOutline, CrimsonErrorDark, CrimsonTintDark)
                            }
                            Surface(
                                color = Obsidian950,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(statusBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = null,
                                            tint = statusColor,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = item.titleMm,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${item.pointsEarned}/${item.maxPoints}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                            )
                                        }
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Slate400,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Attribution Metadata Inputs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = config.originalWorkTitle,
                            onValueChange = onWorkTitleChange,
                            singleLine = true,
                            label = {
                                Text(
                                    text = stringResource(R.string.fairuse_work_title_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.fairuse_work_title_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fairuse_work_title_input"),
                        )

                        OutlinedTextField(
                            value = config.originalCreatorOrStudio,
                            onValueChange = onCreatorChange,
                            singleLine = true,
                            label = {
                                Text(
                                    text = stringResource(R.string.fairuse_creator_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.fairuse_creator_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fairuse_creator_input"),
                        )
                    }

                    // Copy-Ready Fair Use Tabs: Video Card / Description Credit / Claim Dispute
                    Surface(
                        color = Obsidian900,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FairUseCopyTab.entries.forEach { tab ->
                                    val active = tab == selectedCopyTab
                                    Surface(
                                        color = if (active) PurpleTintDark else PurpleCardElevated,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .minimumInteractiveComponentSize()
                                            .clickable { selectedCopyTab = tab }
                                            .testTag("fairuse_tab_${tab.name}"),
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) PureWhite else Slate200,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }

                            val displayedCopy = when (selectedCopyTab) {
                                FairUseCopyTab.ON_VIDEO_CARD -> report.videoCardDisclaimerText
                                FairUseCopyTab.DESCRIPTION_CREDIT -> report.descriptionCreditBlock
                                FairUseCopyTab.YOUTUBE_CHAPTERS -> report.youtubeUploadPackage
                                FairUseCopyTab.DISPUTE_APPEAL -> report.disputeAppealStatement
                            }

                            Text(
                                text = displayedCopy,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onCopyLegalText(displayedCopy) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PurpleAccent400),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("fairuse_copy_text_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = PurpleAccent300,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.fairuse_copy_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                }

                                if (selectedCopyTab == FairUseCopyTab.ON_VIDEO_CARD) {
                                    TextButton(
                                        onClick = { onApplyVideoCardDisclaimer(report.videoCardDisclaimerText) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("fairuse_apply_disclaimer_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Gavel,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.fairuse_apply_disclaimer_btn),
                                            style = MaterialTheme.typography.labelSmall,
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
            }
        }
    }
}
