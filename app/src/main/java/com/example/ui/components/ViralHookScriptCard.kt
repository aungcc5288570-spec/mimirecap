package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.model.ScriptNarrativeTone
import com.example.model.ViralScriptConfig
import com.example.model.ViralScriptUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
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
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViralHookScriptCard(
    config: ViralScriptConfig,
    state: ViralScriptUiState,
    isRewritingScript: Boolean,
    onSelectTone: (ScriptNarrativeTone) -> Unit,
    onAnalyzeHooks: () -> Unit,
    onRewriteFullScript: () -> Unit,
    onApplyOpeningHook: (String) -> Unit,
    onAppendCliffhangerOutro: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("viral_hook_script_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + AI / Score Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(GoldTintDark, PurpleTintDark)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.viral_script_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.viral_script_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }

                if (state is ViralScriptUiState.Ready) {
                    val analysis = state.analysis
                    Surface(
                        color = if (analysis.isAiGenerated) EmeraldTintDark else GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (analysis.isAiGenerated) EmeraldSuccessDark.copy(alpha = 0.6f) else Gold400.copy(alpha = 0.6f),
                        ),
                    ) {
                        Text(
                            text = "${analysis.retentionScore}% Retention",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (analysis.isAiGenerated) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Narrative Tone Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.viral_script_tone_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate400,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ScriptNarrativeTone.entries.forEach { tone ->
                        val selected = tone == config.narrativeTone
                        Surface(
                            color = if (selected) GoldTintDark else Obsidian900,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = !isRewritingScript) { onSelectTone(tone) }
                                .testTag("viral_tone_chip_${tone.name}"),
                        ) {
                            Text(
                                text = "${tone.shortLabel} • ${tone.burmeseLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Gold300 else Slate200,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // Action Buttons: Analyze Hooks & Rewrite Full Script
            val isAnalyzing = state is ViralScriptUiState.Analyzing
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAnalyzeHooks,
                    enabled = !isAnalyzing && !isRewritingScript,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleTintDark.copy(alpha = 0.45f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("viral_analyze_hooks_button"),
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = Gold400,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.viral_script_analyzing),
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.viral_script_analyze_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Button(
                    onClick = onRewriteFullScript,
                    enabled = !isAnalyzing && !isRewritingScript,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .minimumInteractiveComponentSize()
                        .testTag("viral_rewrite_full_script_button"),
                ) {
                    if (isRewritingScript) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = Obsidian950,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.viral_script_rewriting),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.viral_script_rewrite_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (state is ViralScriptUiState.Error) {
                Surface(
                    color = CrimsonTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonErrorDark,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (state is ViralScriptUiState.Ready) {
                val analysis = state.analysis
                HorizontalDivider(color = PurpleBorder.copy(alpha = 0.7f))

                // Strength & Character Consistency Pill Strip
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = Obsidian900,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = analysis.hookStrengthLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                    }

                    analysis.detectedCharacters.take(4).forEach { charName ->
                        Surface(
                            color = PurpleTintDark,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = PurpleAccent300,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = charName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate200,
                                )
                            }
                        }
                    }
                }

                // 3 Viral 3-Second Opening Hooks
                Text(
                    text = stringResource(R.string.viral_script_hooks_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )

                analysis.hooks.forEachIndexed { idx, hook ->
                    Surface(
                        color = Obsidian900,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("viral_hook_item_$idx"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = GoldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = hook.angle.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }

                            SelectionContainer {
                                Text(
                                    text = hook.hookText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PureWhite,
                                )
                            }

                            if (hook.retentionReason.isNotBlank()) {
                                Text(
                                    text = hook.retentionReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PurpleAccent300,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onApplyOpeningHook(hook.hookText) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, Gold400),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("apply_viral_hook_btn_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.viral_script_apply_hook_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onSpeakText(hook.hookText) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.viral_script_listen_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onCopyText(hook.hookText) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = Slate200,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.viral_script_copy_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate200,
                                    )
                                }
                            }
                        }
                    }
                }

                // Cliffhanger Outro Suggestion
                if (analysis.cliffhangerOutro.isNotBlank()) {
                    Surface(
                        color = Obsidian950,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.viral_script_outro_title),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                            Text(
                                text = analysis.cliffhangerOutro,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onAppendCliffhangerOutro(analysis.cliffhangerOutro) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, PurpleAccent400),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("append_viral_outro_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.viral_script_append_outro_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCopyText(analysis.cliffhangerOutro) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.viral_script_copy_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate200,
                                    )
                                }
                            }
                        }
                    }
                }

                // Pacing Tips
                if (analysis.pacingTips.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.viral_script_tips_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate400,
                        )
                        analysis.pacingTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                        }
                    }
                }
            }
        }
    }
}
