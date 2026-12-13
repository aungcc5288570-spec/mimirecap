package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.SubtitleStyleConfig
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@Composable
fun WordByWordViralKaraokeQuickCard(
    subtitleStyle: SubtitleStyleConfig,
    burnInMp4Enabled: Boolean,
    onSelectPreset: (CapCutCaptionPreset) -> Unit,
    onToggleBurnInMp4: (Boolean) -> Unit,
    onOpenTimelineEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontFamily = remember(subtitleStyle.font) {
        FontFamily(Font(subtitleStyle.font.fontResId))
    }
    val activeStyleForPreview = remember(subtitleStyle) {
        if (subtitleStyle.captionAnimation == CaptionAnimationStyle.STATIC) {
            subtitleStyle.copy(
                captionAnimation = CaptionAnimationStyle.KARAOKE_POP_PILL,
                highlightColorArgb = 0xFF34D399L,
                enabled = true,
            )
        } else {
            subtitleStyle.copy(enabled = true)
        }
    }

    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (burnInMp4Enabled) EmeraldSuccessDark.copy(alpha = 0.75f) else PurpleAccent400.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("viral_karaoke_quick_card"),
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
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.karaoke_quick_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.karaoke_quick_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
                if (burnInMp4Enabled) {
                    Surface(
                        color = EmeraldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "BURN-IN ON",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            CapCutLiveSampleStage(
                style = activeStyleForPreview,
                fontFamily = fontFamily,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CapCutCaptionPreset.entries.forEach { preset ->
                    val isSelected = subtitleStyle.captionAnimation != CaptionAnimationStyle.STATIC &&
                        when (preset) {
                            CapCutCaptionPreset.VIRAL_KARAOKE_PILL ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.KARAOKE_POP_PILL &&
                                    subtitleStyle.highlightColorArgb == 0xFF34D399L
                            CapCutCaptionPreset.MYANMAR_REELS_POP ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.KARAOKE_POP_PILL &&
                                    subtitleStyle.highlightColorArgb == 0xFFF5C451L
                            CapCutCaptionPreset.HORMOZI_GOLD ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.HORMOZI_PUNCH
                            CapCutCaptionPreset.CAPCUT_PURPLE_BOX ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.WORD_BOX
                            CapCutCaptionPreset.TIKTOK_NEON ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.KARAOKE_GLOW
                            CapCutCaptionPreset.VIRAL_REVEAL ->
                                subtitleStyle.captionAnimation == CaptionAnimationStyle.WORD_REVEAL
                            CapCutCaptionPreset.MYANMAR_CLASSIC -> false
                        } || (preset == CapCutCaptionPreset.MYANMAR_CLASSIC &&
                        subtitleStyle.captionAnimation == CaptionAnimationStyle.STATIC)

                    Surface(
                        color = if (isSelected) PurpleTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) Color(preset.previewAccentArgb) else PurpleBorder,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPreset(preset) }
                            .testTag("quick_karaoke_preset_${preset.name}"),
                    ) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color(preset.previewAccentArgb) else Slate200,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            Surface(
                color = PurpleCardElevated,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.karaoke_quick_burn_toggle),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = burnInMp4Enabled,
                        onCheckedChange = onToggleBurnInMp4,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = EmeraldSuccessDark,
                            uncheckedTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("quick_karaoke_burn_switch"),
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenTimelineEditor,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("quick_karaoke_open_editor_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoSettings,
                    contentDescription = null,
                    tint = Gold300,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.karaoke_quick_open_editor_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
        }
    }
}
