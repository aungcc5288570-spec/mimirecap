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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SocialKitUiState
import com.example.model.SocialPlatformPreset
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
import com.example.ui.theme.PurpleAccent500
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoSocialKitCard(
    selectedPlatform: SocialPlatformPreset,
    state: SocialKitUiState,
    onSelectPlatform: (SocialPlatformPreset) -> Unit,
    onGenerateClick: () -> Unit,
    onCopyText: (String) -> Unit,
    onSpeakHook: (String) -> Unit,
    onCreateThumbnailClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_social_kit_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + AI / Demo Badge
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PurpleTintDark, GoldTintDark)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.social_kit_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.social_kit_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }

                if (state is SocialKitUiState.Ready) {
                    val isAi = state.kit.isAiGenerated
                    Surface(
                        color = if (isAi) EmeraldTintDark else GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isAi) EmeraldSuccessDark.copy(alpha = 0.55f) else Gold500.copy(alpha = 0.55f),
                        ),
                    ) {
                        Text(
                            text = if (isAi) {
                                stringResource(R.string.social_kit_ai_badge)
                            } else {
                                stringResource(R.string.social_kit_demo_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAi) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Platform Preset Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SocialPlatformPreset.entries.forEach { preset ->
                    val isSelected = preset == selectedPlatform
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPlatform(preset) },
                        label = {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PurpleTintDark,
                            selectedLabelColor = Gold300,
                            containerColor = Obsidian900,
                            labelColor = Slate400,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = PurpleBorder,
                            selectedBorderColor = Gold400.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("social_platform_chip_${preset.name}"),
                    )
                }
            }

            Text(
                text = selectedPlatform.aspectHint,
                style = MaterialTheme.typography.labelSmall,
                color = PurpleAccent300,
            )

            // Generate / Refresh CTA
            val isGenerating = state is SocialKitUiState.Generating
            OutlinedButton(
                onClick = onGenerateClick,
                enabled = !isGenerating,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PurpleTintDark.copy(alpha = 0.5f),
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("generate_social_kit_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Gold400,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.social_kit_generating, selectedPlatform.label),
                        style = MaterialTheme.typography.labelLarge,
                        color = Gold300,
                    )
                } else {
                    Icon(
                        imageVector = if (state is SocialKitUiState.Ready) {
                            Icons.Rounded.Refresh
                        } else {
                            Icons.Rounded.AutoAwesome
                        },
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.social_kit_generate_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Direct Launcher into AI Thumbnail & Cover Studio
            OutlinedButton(
                onClick = onCreateThumbnailClick,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = GoldTintDark.copy(alpha = 0.35f),
                    contentColor = Gold300,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("social_kit_create_thumbnail_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.thumbnail_create_from_kit_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }

            // Error State
            if (state is SocialKitUiState.Error) {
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

            // Ready State: Titles, 3s Hook, Thumbnail Text Overlays, Post Caption & Hashtags
            if (state is SocialKitUiState.Ready) {
                val kit = state.kit

                HorizontalDivider(color = PurpleBorder.copy(alpha = 0.7f))

                // 1. Viral Titles (3 Clickable/Copyable Options)
                if (kit.titles.isNotEmpty()) {
                    SectionSubLabel(
                        icon = Icons.Rounded.Title,
                        label = stringResource(R.string.social_kit_section_titles),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        kit.titles.forEachIndexed { idx, titleText ->
                            Surface(
                                color = Obsidian900,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, PurpleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onCopyText(titleText) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(GoldTintDark),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                        )
                                    }
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Slate200,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onCopyText(titleText) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("copy_social_title_$idx"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.social_kit_copy_item_cd),
                                            tint = Gold400,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. 3-Second Opening Hook with Listen TTS + Copy
                if (kit.openingHook.isNotBlank()) {
                    SectionSubLabel(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.social_kit_section_hook),
                    )
                    Surface(
                        color = GoldTintDark.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = kit.openingHook,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Gold300,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { onSpeakHook(kit.openingHook) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("speak_social_hook_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.social_kit_listen_hook_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Gold300,
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onCopyText(kit.openingHook) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.6f)),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_social_hook_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.social_kit_copy_item_cd),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Thumbnail Text Overlay Badges
                if (kit.thumbnailTexts.isNotEmpty()) {
                    SectionSubLabel(
                        icon = Icons.Rounded.Campaign,
                        label = stringResource(R.string.social_kit_section_thumb),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        kit.thumbnailTexts.forEachIndexed { idx, badgeText ->
                            Surface(
                                color = Obsidian950,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, Gold400),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCopyText(badgeText) }
                                    .testTag("copy_thumbnail_text_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Gold400,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.social_kit_copy_item_cd),
                                        tint = Slate400,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Post Caption
                if (kit.captionPost.isNotBlank()) {
                    SectionSubLabel(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.social_kit_section_caption),
                    )
                    Surface(
                        color = Obsidian900,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SelectionContainer(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = kit.captionPost,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate200,
                                )
                            }
                            IconButton(
                                onClick = { onCopyText(kit.captionPost) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_social_caption_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.social_kit_copy_item_cd),
                                    tint = Gold400,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // 5. Hashtags & Full Kit Copy Actions
                if (kit.hashtags.isNotEmpty()) {
                    SectionSubLabel(
                        icon = Icons.Rounded.Tag,
                        label = stringResource(R.string.social_kit_section_hashtags),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        kit.hashtags.forEachIndexed { idx, tag ->
                            Surface(
                                color = PurpleTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleAccent500.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onCopyText(tag) }
                                    .testTag("copy_hashtag_$idx"),
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PurpleAccent300,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (kit.hashtags.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onCopyText(kit.hashtags.joinToString(" ")) },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, Gold500.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("copy_social_hashtags_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.social_kit_copy_tags_btn),
                                style = MaterialTheme.typography.labelLarge,
                                color = Gold300,
                                maxLines = 1,
                            )
                        }
                    }

                    Button(
                        onClick = { onCopyText(kit.formatAllAsShareText()) },
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_all_social_kit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.social_kit_copy_all_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionSubLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Gold400,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
    }
}
