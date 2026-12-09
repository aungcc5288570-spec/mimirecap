package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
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
import com.example.model.ChannelStylePreset
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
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

@Composable
fun ChannelPresetQuickBarCard(
    presets: List<ChannelStylePreset>,
    activePresetId: String?,
    enabled: Boolean = true,
    onApplyPreset: (String) -> Unit,
    onSavePreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    val activePreset = presets.firstOrNull { it.id == activePresetId }

    Surface(
        color = PurpleCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (activePreset != null) Gold400.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_preset_quick_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        tint = if (activePreset != null) Gold400 else PurpleAccent300,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.channel_preset_quick_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = activePreset?.name ?: stringResource(R.string.channel_preset_none_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activePreset != null) Gold300 else Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    enabled = enabled,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("channel_preset_quick_save_button"),
                ) {
                    Text(
                        text = stringResource(R.string.channel_preset_save_short_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }

            if (presets.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(presets, key = { it.id }) { preset ->
                        val isActive = preset.id == activePresetId
                        Surface(
                            color = if (isActive) GoldTintDark else PurpleCardSurface,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isActive) Gold400 else PurpleBorder,
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = enabled) { onApplyPreset(preset.id) }
                                .testTag("channel_preset_chip_${preset.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) Gold300 else Slate200,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (activePreset != null) {
                val badges = activePreset.buildFeatureBadges().take(4).joinToString(" • ")
                Text(
                    text = badges,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (showSaveDialog) {
        SaveChannelPresetDialog(
            initialName = activePreset?.takeIf { !it.isBuiltInStarter }?.name.orEmpty(),
            onDismiss = { showSaveDialog = false },
            onConfirmSave = { enteredName ->
                onSavePreset(enteredName)
                showSaveDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelPresetManagerCard(
    presets: List<ChannelStylePreset>,
    activePresetId: String?,
    onApplyPreset: (String) -> Unit,
    onSavePreset: (String) -> Unit,
    onOverwritePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("channel_preset_manager_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Style,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.channel_preset_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.channel_preset_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            Button(
                onClick = { showSaveDialog = true },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("channel_preset_save_new_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.channel_preset_save_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            HorizontalDivider(color = PurpleBorder)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.forEach { preset ->
                    val isActive = preset.id == activePresetId
                    Surface(
                        color = if (isActive) PurpleTintDark else PurpleCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isActive) Gold400 else PurpleBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_preset_item_${preset.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Surface(
                                            color = if (preset.isBuiltInStarter) PurpleCardSurface else GoldTintDark,
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = if (preset.isBuiltInStarter) {
                                                    stringResource(R.string.channel_preset_starter_badge)
                                                } else {
                                                    stringResource(R.string.channel_preset_custom_badge)
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (preset.isBuiltInStarter) PurpleAccent300 else Gold300,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    if (preset.tagline.isNotBlank()) {
                                        Text(
                                            text = preset.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate400,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                if (!preset.isBuiltInStarter) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onOverwritePreset(preset.id) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("channel_preset_update_${preset.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = stringResource(R.string.channel_preset_update_cd),
                                                tint = PurpleAccent300,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeletePreset(preset.id) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("channel_preset_delete_${preset.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.channel_preset_delete_cd),
                                                tint = CrimsonErrorDark,
                                            )
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                preset.buildFeatureBadges().forEach { badge ->
                                    Surface(
                                        color = PurpleCardSurface,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, PurpleBorder),
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate200,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = if (isActive) EmeraldTintDark else PurpleCardSurface,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) EmeraldSuccessDark else PurpleAccent400.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onApplyPreset(preset.id) }
                                    .testTag("channel_preset_apply_${preset.id}"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (isActive) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldSuccessDark,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = if (isActive) {
                                                stringResource(R.string.channel_preset_applied_badge)
                                            } else {
                                                stringResource(R.string.channel_preset_apply_btn)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) EmeraldSuccessDark else Gold300,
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

    if (showSaveDialog) {
        SaveChannelPresetDialog(
            initialName = "",
            onDismiss = { showSaveDialog = false },
            onConfirmSave = { enteredName ->
                onSavePreset(enteredName)
                showSaveDialog = false
            },
        )
    }
}

@Composable
fun SaveChannelPresetDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirmSave: (String) -> Unit,
) {
    var presetName by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PurpleCardSurface,
        titleContentColor = PureWhite,
        textContentColor = Slate200,
        title = {
            Text(
                text = stringResource(R.string.channel_preset_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.channel_preset_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate200,
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { if (it.length <= 36) presetName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.channel_preset_name_label)) },
                    placeholder = { Text(stringResource(R.string.channel_preset_name_hint)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedLabelColor = Gold300,
                        unfocusedLabelColor = Slate400,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = Gold400,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("channel_preset_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSave(presetName) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("channel_preset_dialog_save_button"),
            ) {
                Text(
                    text = stringResource(R.string.channel_preset_confirm_save_btn),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("channel_preset_dialog_cancel_button"),
            ) {
                Text(
                    text = stringResource(R.string.channel_preset_cancel_btn),
                    color = Slate200,
                )
            }
        },
    )
}
