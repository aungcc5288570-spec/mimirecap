package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CopyrightPreCheckFlag
import com.example.model.CopyrightRiskLevel
import com.example.model.PreCheckPlatform
import com.example.model.PreCheckSeverity
import com.example.model.ViralPreCheckReport
import com.example.model.ViralPreCheckState
import com.example.model.ViralTitleSuggestion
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
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViralPreCheckScreen(
    state: ViralPreCheckState,
    onClose: () -> Unit,
    onSelectPlatform: (PreCheckPlatform) -> Unit,
    onAutoFillFromProject: () -> Unit,
    onTitleChange: (String) -> Unit,
    onHookChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onHashtagsChange: (String) -> Unit,
    onToggleVoiceover: (Boolean) -> Unit,
    onToggleVisualShield: (Boolean) -> Unit,
    onToggleSubtitles: (Boolean) -> Unit,
    onToggleFairUseDisclaimer: (Boolean) -> Unit,
    onRunLocalCheck: () -> Unit,
    onRunAiCheck: () -> Unit,
    onApplySuggestedTitle: (ViralTitleSuggestion) -> Unit,
    onApplySuggestedHook: (String) -> Unit,
    onApplyRecommendedHashtags: (List<String>) -> Unit,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val copiedToast = stringResource(R.string.precheck_copied_msg)
    val copyText: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Mini Recap Pre-Check", value))
        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom),
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("viral_precheck_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Studio Header
            Surface(
                color = Obsidian950.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("precheck_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_to_dashboard),
                            tint = PureWhite,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FactCheck,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.precheck_studio_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.precheck_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Scrollable Adaptive Body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Platform + Auto-fill Card
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = PurpleCardSurface,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.precheck_platform_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                    )
                                    if (state.hasActiveProjectSeed) {
                                        Surface(
                                            shape = CircleShape,
                                            color = PurpleTintDark,
                                            border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .minimumInteractiveComponentSize()
                                                .clickable(onClick = onAutoFillFromProject)
                                                .testTag("precheck_autofill_button"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = PurpleAccent300,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.precheck_autofill_btn),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PureWhite,
                                                )
                                            }
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PreCheckPlatform.entries.forEach { platform ->
                                        val selected = state.platform == platform
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) GoldTintDark else Obsidian900,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) Gold400 else PurpleBorder,
                                            ),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .minimumInteractiveComponentSize()
                                                .clickable { onSelectPlatform(platform) }
                                                .testTag("precheck_platform_${platform.id}"),
                                        ) {
                                            Text(
                                                text = platform.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) Gold300 else Slate200,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Draft Metadata Inputs
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = PurpleCardSurface,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Title + live char meter
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.precheck_title_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                        )
                                        val len = state.draftTitle.trim().length
                                        val overLimit = len > state.platform.maxTitleChars
                                        val inSweetSpot = len in state.platform.idealTitleMinChars..state.platform.idealTitleMaxChars
                                        Text(
                                            text = "$len / ${state.platform.maxTitleChars}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                overLimit -> CrimsonErrorDark
                                                inSweetSpot -> EmeraldSuccessDark
                                                else -> Gold300
                                            },
                                        )
                                    }
                                    OutlinedTextField(
                                        value = state.draftTitle,
                                        onValueChange = onTitleChange,
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.precheck_title_placeholder),
                                                color = Slate400,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        },
                                        minLines = 2,
                                        maxLines = 3,
                                        colors = preCheckTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("precheck_title_input"),
                                    )
                                }

                                // Opening Hook (First 3 Seconds)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.precheck_hook_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                    OutlinedTextField(
                                        value = state.openingHook,
                                        onValueChange = onHookChange,
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.precheck_hook_placeholder),
                                                color = Slate400,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        },
                                        minLines = 2,
                                        maxLines = 4,
                                        colors = preCheckTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("precheck_hook_input"),
                                    )
                                }

                                // Description / Script Snippet
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.precheck_description_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                    OutlinedTextField(
                                        value = state.descriptionOrScript,
                                        onValueChange = onDescriptionChange,
                                        minLines = 3,
                                        maxLines = 5,
                                        colors = preCheckTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("precheck_description_input"),
                                    )
                                }

                                // Hashtags
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.precheck_hashtags_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                    OutlinedTextField(
                                        value = state.hashtags,
                                        onValueChange = onHashtagsChange,
                                        singleLine = true,
                                        placeholder = {
                                            Text(
                                                text = "#MovieRecapMM #ဇာတ်လမ်းအကျဉ်း",
                                                color = Slate400,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        },
                                        colors = preCheckTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("precheck_hashtags_input"),
                                    )
                                }
                            }
                        }
                    }

                    // Safeguard Switches
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = PurpleCardSurface,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = EmeraldSuccessDark,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.precheck_safeguards_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                }
                                SafeguardSwitchRow(
                                    label = stringResource(R.string.precheck_toggle_voiceover),
                                    checked = state.hasVoiceover,
                                    onCheckedChange = onToggleVoiceover,
                                    testTag = "precheck_switch_voiceover",
                                )
                                SafeguardSwitchRow(
                                    label = stringResource(R.string.precheck_toggle_shield),
                                    checked = state.hasVisualShield,
                                    onCheckedChange = onToggleVisualShield,
                                    testTag = "precheck_switch_shield",
                                )
                                SafeguardSwitchRow(
                                    label = stringResource(R.string.precheck_toggle_subtitles),
                                    checked = state.hasSubtitles,
                                    onCheckedChange = onToggleSubtitles,
                                    testTag = "precheck_switch_subtitles",
                                )
                                SafeguardSwitchRow(
                                    label = stringResource(R.string.precheck_toggle_disclaimer),
                                    checked = state.includeFairUseDisclaimer,
                                    onCheckedChange = onToggleFairUseDisclaimer,
                                    testTag = "precheck_switch_disclaimer",
                                )
                            }
                        }
                    }

                    // Action Buttons (Instant Local + AI Deep Check)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onRunLocalCheck,
                                enabled = !state.isAnalyzingAi,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold300),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_run_local_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.precheck_run_local_btn),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Button(
                                onClick = onRunAiCheck,
                                enabled = !state.isAnalyzingAi,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_run_ai_button"),
                            ) {
                                if (state.isAnalyzingAi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Obsidian950,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.precheck_analyzing_ai),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.precheck_run_ai_btn),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    if (!state.errorMessage.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = CrimsonTintDark,
                                border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonErrorDark,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    // Results Section
                    val report = state.report
                    if (report != null) {
                        item {
                            PreCheckScoreOverviewCard(report = report)
                        }

                        item {
                            PreCheckHookAndStrengthsCard(report = report)
                        }

                        item {
                            PreCheckCopyrightFlagsCard(flags = report.copyrightFlags)
                        }

                        item {
                            PreCheckSuggestedTitlesCard(
                                suggestions = report.suggestedTitles,
                                onApplyTitle = onApplySuggestedTitle,
                                onCopy = copyText,
                            )
                        }

                        item {
                            PreCheckSuggestedHooksCard(
                                hooks = report.suggestedHooks,
                                onApplyHook = onApplySuggestedHook,
                                onCopy = copyText,
                            )
                        }

                        item {
                            PreCheckSafeDescriptionCard(
                                report = report,
                                onApplyHashtags = { onApplyRecommendedHashtags(report.recommendedHashtags) },
                                onCopy = copyText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeguardSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Slate200,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Obsidian950,
                checkedTrackColor = EmeraldSuccessDark,
                uncheckedThumbColor = Slate400,
                uncheckedTrackColor = Obsidian900,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun PreCheckScoreOverviewCard(
    report: ViralPreCheckReport,
) {
    val riskColor = when (report.riskLevel) {
        CopyrightRiskLevel.LOW -> EmeraldSuccessDark
        CopyrightRiskLevel.MEDIUM -> Gold400
        CopyrightRiskLevel.HIGH -> CrimsonErrorDark
    }
    val riskBg = when (report.riskLevel) {
        CopyrightRiskLevel.LOW -> EmeraldTintDark
        CopyrightRiskLevel.MEDIUM -> GoldTintDark
        CopyrightRiskLevel.HIGH -> CrimsonTintDark
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardElevated,
        border = BorderStroke(1.2.dp, riskColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("precheck_score_overview_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = riskBg,
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = report.riskLevel.labelMm,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = riskColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                if (report.usedAiDeepAnalysis) {
                    Surface(
                        shape = CircleShape,
                        color = PurpleTintDark,
                        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "Gemini AI Audited",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScoreMeterTile(
                    title = stringResource(R.string.precheck_ctr_score_title),
                    score = report.ctrScore,
                    accent = if (report.ctrScore >= 75) EmeraldSuccessDark else if (report.ctrScore >= 50) Gold400 else CrimsonErrorDark,
                    icon = Icons.Rounded.TrendingUp,
                    modifier = Modifier.weight(1f),
                )
                ScoreMeterTile(
                    title = stringResource(R.string.precheck_safety_score_title),
                    score = report.copyrightSafetyScore,
                    accent = riskColor,
                    icon = Icons.Rounded.Security,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = report.overallReadinessLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PureWhite,
            )
        }
    }
}

@Composable
private fun ScoreMeterTile(
    title: String,
    score: Int,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 320),
        label = "precheck_score_anim",
    )

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Obsidian900,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "$score / 100",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accent,
                trackColor = PurpleCardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun PreCheckHookAndStrengthsCard(
    report: ViralPreCheckReport,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.precheck_hook_feedback_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )
            Text(
                text = report.hookFeedback,
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
            )

            AnimatedVisibility(visible = report.titleStrengths.isNotEmpty() || report.titleWarnings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = PurpleBorder)
                    Text(
                        text = stringResource(R.string.precheck_title_analysis_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    report.titleStrengths.forEach { item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp),
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                        }
                    }
                    report.titleWarnings.forEach { warn ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp),
                            )
                            Text(
                                text = warn,
                                style = MaterialTheme.typography.bodySmall,
                                color = Gold300,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreCheckCopyrightFlagsCard(
    flags: List<CopyrightPreCheckFlag>,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.precheck_copyright_flags_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
            )

            flags.forEach { flag ->
                val accent = when (flag.severity) {
                    PreCheckSeverity.CRITICAL -> CrimsonErrorDark
                    PreCheckSeverity.WARNING -> Gold400
                    PreCheckSeverity.PASS -> EmeraldSuccessDark
                    PreCheckSeverity.INFO -> PurpleAccent300
                }
                val bg = when (flag.severity) {
                    PreCheckSeverity.CRITICAL -> CrimsonTintDark
                    PreCheckSeverity.WARNING -> GoldTintDark
                    PreCheckSeverity.PASS -> EmeraldTintDark
                    PreCheckSeverity.INFO -> PurpleTintDark
                }
                val icon = when (flag.severity) {
                    PreCheckSeverity.CRITICAL -> Icons.Rounded.ErrorOutline
                    PreCheckSeverity.WARNING -> Icons.Rounded.WarningAmber
                    PreCheckSeverity.PASS -> Icons.Rounded.CheckCircle
                    PreCheckSeverity.INFO -> Icons.Rounded.Info
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = bg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = flag.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                        }
                        if (flag.detail.isNotBlank()) {
                            Text(
                                text = flag.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                        }
                        if (flag.fixHint.isNotBlank()) {
                            Text(
                                text = "ဖြေရှင်းနည်း: ${flag.fixHint}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Gold300,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreCheckSuggestedTitlesCard(
    suggestions: List<ViralTitleSuggestion>,
    onApplyTitle: (ViralTitleSuggestion) -> Unit,
    onCopy: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardElevated,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.precheck_suggested_titles_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )

            suggestions.forEachIndexed { index, suggestion ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Obsidian900,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = suggestion.styleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                            Text(
                                text = "Est. CTR ${suggestion.estimatedCtrScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                            )
                        }
                        Text(
                            text = suggestion.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        if (suggestion.reason.isNotBlank()) {
                            Text(
                                text = suggestion.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = { onCopy(suggestion.title) },
                                border = BorderStroke(1.dp, PurpleBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_copy_title_$index"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.precheck_copy_btn))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onApplyTitle(suggestion) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_apply_title_$index"),
                            ) {
                                Text(
                                    text = stringResource(R.string.precheck_apply_btn),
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
private fun PreCheckSuggestedHooksCard(
    hooks: List<String>,
    onApplyHook: (String) -> Unit,
    onCopy: (String) -> Unit,
) {
    if (hooks.isEmpty()) return
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.precheck_suggested_hooks_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
            )
            hooks.forEachIndexed { idx, hook ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Obsidian900,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = hook,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = { onCopy(hook) },
                                border = BorderStroke(1.dp, PurpleBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate200),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_copy_hook_$idx"),
                            ) {
                                Text(stringResource(R.string.precheck_copy_btn))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onApplyHook(hook) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurpleAccent400,
                                    contentColor = PureWhite,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("precheck_apply_hook_$idx"),
                            ) {
                                Text(
                                    text = stringResource(R.string.precheck_apply_btn),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreCheckSafeDescriptionCard(
    report: ViralPreCheckReport,
    onApplyHashtags: () -> Unit,
    onCopy: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.precheck_safe_desc_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldSuccessDark,
            )

            if (report.recommendedHashtags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    report.recommendedHashtags.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = Obsidian900,
                            border = BorderStroke(1.dp, PurpleBorder),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = PurpleAccent300,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = Obsidian900,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = report.safeDescriptionDraft,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate200,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onApplyHashtags,
                    border = BorderStroke(1.dp, PurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold300),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("precheck_apply_hashtags_button"),
                ) {
                    Text("Hashtags သုံးမည်")
                }

                Button(
                    onClick = { onCopy(report.safeDescriptionDraft) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccessDark,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("precheck_copy_description_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.precheck_copy_btn),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun preCheckTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    focusedContainerColor = Obsidian900,
    unfocusedContainerColor = Obsidian900,
    focusedBorderColor = Gold400,
    unfocusedBorderColor = PurpleBorder,
    cursorColor = Gold400,
)
