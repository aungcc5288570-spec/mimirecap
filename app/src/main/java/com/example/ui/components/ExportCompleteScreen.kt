package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.ExportDurationAuditResult
import com.example.model.DeviceSaveState
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import java.io.File

/**
 * Full-screen Export Complete destination ("သင့်ဗီဒီယို").
 * Mirrors the uploaded export-ready design with Watch Video, Share,
 * Keep Original Files confirmation, Gallery/Files saving, and Home actions.
 */
@Composable
fun ExportCompleteScreen(
    sourceTitle: String,
    exportedFilePath: String,
    keepOriginalFilesConfirmed: Boolean,
    saveState: DeviceSaveState,
    onBackToEditor: () -> Unit,
    onKeepOriginalFiles: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSaveToFiles: () -> Unit,
    onGoHome: () -> Unit,
    isExporting: Boolean = false,
    exportProgress: Float = 1f,
    resolutionLabel: String = "",
    durationLabel: String = "",
    durationAudit: ExportDurationAuditResult? = null,
    clipCount: Int = 0,
    freezeClipCount: Int = 0,
    strictSyncRetryUsed: Boolean = false,
    onRetryExport: (() -> Unit)? = null,
    onCopyErrorDetails: (() -> Unit)? = null,
    onCancelExport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToEditor)

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var actionMessage by remember { mutableStateOf<String?>(null) }
    val isSavingDevice = saveState is DeviceSaveState.Saving
    val noPlayerMsg = stringResource(R.string.export_complete_no_player)
    val fileMissingMsg = stringResource(R.string.export_complete_file_missing)
    val copiedMsg = stringResource(R.string.export_duration_copied_msg)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .testTag("export_complete_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top Back Pill Button: ‹ ပြန်သွားမယ်
            OutlinedButton(
                onClick = onBackToEditor,
                shape = CircleShape,
                border = BorderStroke(1.dp, PurpleBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PurpleCardSurface.copy(alpha = 0.45f),
                    contentColor = PureWhite,
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("export_complete_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.export_complete_back_btn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PureWhite,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Yellow Upload / Export Icon + Title + Subtitle
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = stringResource(R.string.export_complete_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.export_complete_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400,
                )
            }

            // Summary Card (Title, Done Status, Progress Bar, Keep Originals)
            Surface(
                color = PurpleCardSurface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_complete_summary_card"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                        )
                        Text(
                            text = sourceTitle.ifBlank { "Mini Recap Video" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val safePct = (exportProgress.coerceIn(0f, 1f) * 100f).toInt()
                    val statusText = when {
                        isExporting && safePct < 20 -> stringResource(R.string.export_progress_preparing_pct, safePct)
                        isExporting -> stringResource(R.string.export_progress_status_pct, safePct)
                        else -> stringResource(R.string.export_complete_done_status)
                    }
                    if (resolutionLabel.isNotBlank() || durationLabel.isNotBlank()) {
                        Text(
                            text = listOf(resolutionLabel, durationLabel).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400,
                        )
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold400,
                        modifier = Modifier.testTag("export_complete_status_text"),
                    )

                    LinearProgressIndicator(
                        progress = { if (isExporting) exportProgress.coerceIn(0.02f, 1f) else 1f },
                        color = Gold400,
                        trackColor = Obsidian950,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )

                    Text(
                        text = if (isExporting) {
                            stringResource(R.string.export_progress_keep_screen_warning)
                        } else {
                            stringResource(R.string.export_complete_keep_originals_note)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isExporting) Gold300 else Slate400,
                    )

                    if (!isExporting) {
                        if (durationAudit != null && durationAudit.hasMismatch) {
                            Surface(
                                color = Gold400.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_duration_mismatch_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = stringResource(R.string.export_duration_mismatch_title),
                                            tint = Gold400,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.export_duration_mismatch_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.export_duration_mismatch_detail,
                                            ExportDurationAuditResult.formatPreciseDuration(durationAudit.targetDurationMs),
                                            ExportDurationAuditResult.formatPreciseDuration(durationAudit.videoTrackDurationMs),
                                            ExportDurationAuditResult.formatPreciseDuration(durationAudit.containerDurationMs),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Gold300,
                                    )
                                    if (onRetryExport != null) {
                                        OutlinedButton(
                                            onClick = onRetryExport,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, Gold400),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("export_duration_mismatch_retry_btn"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = Gold300,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.export_duration_mismatch_retry_btn),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Gold300,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val report = durationAudit.buildDiagnosticReport(
                                                sourceTitle = sourceTitle,
                                                resolutionLabel = resolutionLabel,
                                                clipCount = clipCount,
                                                freezeClipCount = freezeClipCount,
                                                strictSyncRetry = strictSyncRetryUsed,
                                            )
                                            clipboardManager.setText(AnnotatedString(report))
                                            actionMessage = copiedMsg
                                            onCopyErrorDetails?.invoke()
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, PurpleBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("export_duration_copy_details_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.export_duration_copy_details_btn),
                                            tint = Slate200,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.export_duration_copy_details_btn),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Slate200,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        } else if (durationAudit != null) {
                            Surface(
                                color = EmeraldTintDark.copy(alpha = 0.65f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_duration_synced_badge"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldSuccessDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.export_duration_synced_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldSuccessDark,
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                        onClick = onKeepOriginalFiles,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (keepOriginalFilesConfirmed) EmeraldSuccessDark else PurpleBorder,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (keepOriginalFilesConfirmed) {
                                EmeraldSuccessDark.copy(alpha = 0.16f)
                            } else {
                                Color.Transparent
                            },
                            contentColor = if (keepOriginalFilesConfirmed) EmeraldSuccessDark else PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("export_complete_keep_originals_btn"),
                    ) {
                        if (keepOriginalFilesConfirmed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (keepOriginalFilesConfirmed) {
                                stringResource(R.string.export_complete_keep_originals_confirmed)
                            } else {
                                stringResource(R.string.export_complete_keep_originals_btn)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Direct Gallery / Files quick save buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSaveToGallery,
                            enabled = !isSavingDevice,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("export_complete_save_gallery_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.save_to_gallery_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onSaveToFiles,
                            enabled = !isSavingDevice,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("export_complete_save_files_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.save_to_files_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    DeviceSaveProgressBanner(saveState = saveState)
                    }
                }
            }

            if (!actionMessage.isNullOrBlank()) {
                Text(
                    text = actionMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold300,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (isExporting) {
                OutlinedButton(
                    onClick = onCancelExport,
                    shape = CircleShape,
                    border = BorderStroke(1.2.dp, com.example.ui.theme.CrimsonErrorDark.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = com.example.ui.theme.CrimsonTintDark.copy(alpha = 0.45f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("export_progress_stop_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.export_progress_stop_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
            } else {
                // Primary Action: Video ကြည့်မယ်
                Button(
                    onClick = {
                        val err = launchExportedVideoPlayer(context, exportedFilePath, noPlayerMsg, fileMissingMsg)
                        actionMessage = err
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = PureWhite,
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PurpleAccent400, PurpleAccent300)
                            )
                        )
                        .minimumInteractiveComponentSize()
                        .testTag("export_complete_watch_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.export_complete_watch_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                // Secondary Action: မျှဝေမယ်
                OutlinedButton(
                    onClick = {
                        val err = shareExportedVideoFile(context, exportedFilePath, sourceTitle, fileMissingMsg)
                        actionMessage = err
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleCardSurface.copy(alpha = 0.45f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("export_complete_share_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.export_complete_share_btn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                    )
                }
            }

            // Tertiary Action: ပင်မစာမျက်နှာ
            OutlinedButton(
                onClick = onGoHome,
                shape = CircleShape,
                border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Slate200,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("export_complete_home_btn"),
            ) {
                Text(
                    text = stringResource(R.string.export_complete_home_btn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate200,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun launchExportedVideoPlayer(
    context: Context,
    filePath: String,
    noPlayerMsg: String,
    fileMissingMsg: String,
): String? {
    val file = File(filePath)
    if (!file.exists() || file.length() == 0L) return fileMissingMsg
    return try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(viewIntent)
        null
    } catch (_: ActivityNotFoundException) {
        noPlayerMsg
    } catch (e: Exception) {
        e.message ?: noPlayerMsg
    }
}

private fun shareExportedVideoFile(
    context: Context,
    filePath: String,
    title: String,
    fileMissingMsg: String,
): String? {
    val file = File(filePath)
    if (!file.exists() || file.length() == 0L) return fileMissingMsg
    return try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Mini Recap Video" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, title.ifBlank { "Share Video" }).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        null
    } catch (e: Exception) {
        e.message ?: fileMissingMsg
    }
}
