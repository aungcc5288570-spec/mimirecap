package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceMediaSaver
import com.example.model.AutoDisclaimerConfig
import com.example.model.DeviceSaveState
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoDisclaimerCard(
    config: AutoDisclaimerConfig,
    onToggleEnabled: (Boolean) -> Unit,
    onTextChange: (String) -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (config.enabled) Gold400.copy(alpha = 0.55f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_disclaimer_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(19.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.disclaimer_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.disclaimer_enable_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (config.enabled) Gold300 else Slate400,
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("auto_disclaimer_switch"),
                )
            }

            Text(
                text = stringResource(R.string.disclaimer_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            if (config.enabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AutoDisclaimerConfig.PRESETS.forEach { (presetName, presetBody) ->
                        val active = config.text.trim() == presetBody.trim()
                        Surface(
                            color = if (active) GoldTintDark else PurpleCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .minimumInteractiveComponentSize()
                                .clickable { onTextChange(presetBody) }
                                .testTag("disclaimer_preset_${presetName.replace(" ", "_")}"),
                        ) {
                            Text(
                                text = presetName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) Gold300 else Slate200,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = config.text,
                    onValueChange = onTextChange,
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.disclaimer_input_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = Gold400,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_disclaimer_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onResetDefault,
                        modifier = Modifier.testTag("auto_disclaimer_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.disclaimer_reset_default),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceSaveProgressBanner(
    saveState: DeviceSaveState,
    modifier: Modifier = Modifier,
) {
    when (saveState) {
        DeviceSaveState.Idle -> Unit
        is DeviceSaveState.Saving -> {
            Surface(
                color = PurpleTintDark,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.55f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("device_save_progress_banner"),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = saveState.targetLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                        Text(
                            text = "${(saveState.progress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { saveState.progress.coerceIn(0f, 1f) },
                        color = Gold400,
                        trackColor = Obsidian950,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${DeviceMediaSaver.formatBytesMb(saveState.bytesCopied)} / ${DeviceMediaSaver.formatBytesMb(saveState.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }
            }
        }
        is DeviceSaveState.Saved -> {
            Surface(
                color = EmeraldTintDark,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("device_save_completed_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "Saved to Device",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                        )
                        Text(
                            text = saveState.destinationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                        )
                    }
                }
            }
        }
        is DeviceSaveState.Failed -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("device_save_failed_banner"),
            ) {
                Text(
                    text = saveState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}
