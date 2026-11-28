package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AppUpdateReleaseInfo
import com.example.model.AppUpdateUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@Composable
fun AppUpdateModalDialog(
    state: AppUpdateUiState,
    onStartUpdate: (AppUpdateReleaseInfo) -> Unit,
    onInstallDownloadedApk: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val release = when (state) {
        is AppUpdateUiState.Available -> state.release
        is AppUpdateUiState.Downloading -> state.release
        is AppUpdateUiState.ReadyToInstall -> state.release
        is AppUpdateUiState.Error -> state.release
        else -> return
    }

    val isDownloading = state is AppUpdateUiState.Downloading
    val downloadPct = (state as? AppUpdateUiState.Downloading)?.progressPercent ?: 0
    val isReady = state is AppUpdateUiState.ReadyToInstall
    val notesScroll = rememberScrollState()

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardSurface,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("app_update_modal_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = GoldTintDark,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = release.displayVersion,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.update_dialog_title, release.displayVersion),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    modifier = Modifier.testTag("app_update_title"),
                )

                Text(
                    text = stringResource(R.string.update_dialog_subtitle, release.displayVersion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Gold300,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("app_update_subtitle"),
                )

                Text(
                    text = stringResource(R.string.update_whats_new_header),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )

                Surface(
                    color = Obsidian950,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp, max = 210.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(notesScroll)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = release.releaseNotes.ifBlank {
                                stringResource(R.string.update_whats_new_fallback)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.testTag("app_update_release_notes"),
                        )
                    }
                }

                if (state is AppUpdateUiState.Downloading) {
                    Surface(
                        color = PurpleCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_update_progress_box"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.update_downloading_pct, state.progressPercent),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                                if (state.totalBytes > 0L) {
                                    val dlMb = state.downloadedBytes / (1024f * 1024f)
                                    val totMb = state.totalBytes / (1024f * 1024f)
                                    Text(
                                        text = String.format(java.util.Locale.US, "%.1f / %.1f MB", dlMb, totMb),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (state.progressPercent.coerceIn(0, 100) / 100f) },
                                color = Gold400,
                                trackColor = Obsidian950,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }

                if (state is AppUpdateUiState.ReadyToInstall) {
                    Surface(
                        color = EmeraldTintDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.update_ready_install_hint),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                if (state is AppUpdateUiState.Error) {
                    Surface(
                        color = CrimsonTintDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.update_direct_install_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )

                Button(
                    onClick = {
                        when (state) {
                            is AppUpdateUiState.ReadyToInstall -> onInstallDownloadedApk(state.apkFilePath)
                            is AppUpdateUiState.Downloading -> Unit
                            else -> onStartUpdate(release)
                        }
                    },
                    enabled = !isDownloading,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isReady) EmeraldSuccessDark else Gold400,
                        contentColor = Obsidian950,
                        disabledContainerColor = Gold400.copy(alpha = 0.45f),
                        disabledContentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("app_update_primary_button"),
                ) {
                    when {
                        isDownloading -> {
                            CircularProgressIndicator(
                                color = Obsidian950,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.update_downloading_pct, downloadPct),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        isReady -> {
                            Text(
                                text = stringResource(R.string.update_btn_install_now),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        state is AppUpdateUiState.Error -> {
                            Text(
                                text = stringResource(R.string.update_btn_retry),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        else -> {
                            Text(
                                text = stringResource(R.string.update_btn_now),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, PurpleBorder),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("app_update_later_button"),
                ) {
                    Text(
                        text = stringResource(R.string.update_btn_later),
                        style = MaterialTheme.typography.labelLarge,
                        color = Slate200,
                    )
                }
            }
        }
    }
}
