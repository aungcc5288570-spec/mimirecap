package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnimatedCaptionEngine
import com.example.data.BackgroundExportJobState
import com.example.data.SrtFormatter
import com.example.model.BatchAutoQueueState
import com.example.model.BatchQueueConfig
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueItemStatus
import com.example.model.BatchQueueSourceKind
import com.example.model.CapCutCaptionPreset
import com.example.model.SubtitleStyleConfig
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
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchAutoQueueScreen(
    state: BatchAutoQueueState,
    backgroundExportState: BackgroundExportJobState,
    canAddCurrentInput: Boolean,
    currentInputLabel: String?,
    onClose: () -> Unit,
    onEnqueueVideos: (List<android.net.Uri>) -> Unit,
    onEnqueueUrls: (String) -> Unit,
    onEnqueueCurrentInput: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onMoveItem: (String, Int) -> Unit,
    onClearCompleted: () -> Unit,
    onRetryFailed: () -> Unit,
    onUpdateConfig: ((BatchQueueConfig) -> BatchQueueConfig) -> Unit,
    onStartQueue: () -> Unit,
    onCancelQueue: () -> Unit,
    onSaveItemToGallery: (String) -> Unit,
    onCopySocialKit: (String) -> Unit,
    onOpenItemInTimeline: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    var showMultiUrlDialog by remember { mutableStateOf(false) }
    var multiUrlDraft by remember { mutableStateOf("") }

    val multiVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onEnqueueVideos(uris)
            }
        },
    )

    val startBatchWithNotificationPermission = rememberBackgroundExportStarter(
        onLaunchExport = onStartQueue,
    )

    if (showMultiUrlDialog) {
        AlertDialog(
            onDismissRequest = { showMultiUrlDialog = false },
            containerColor = PurpleCardElevated,
            titleContentColor = PureWhite,
            textContentColor = Slate200,
            title = {
                Text(
                    text = stringResource(R.string.batch_queue_add_urls_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.batch_queue_add_urls_dialog_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                    OutlinedTextField(
                        value = multiUrlDraft,
                        onValueChange = { multiUrlDraft = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.batch_queue_add_urls_placeholder),
                                color = Slate400,
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_queue_multi_url_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEnqueueUrls(multiUrlDraft)
                        multiUrlDraft = ""
                        showMultiUrlDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = stringResource(R.string.batch_queue_add_urls_confirm),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showMultiUrlDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = stringResource(R.string.batch_queue_add_urls_cancel),
                        color = Slate200,
                    )
                }
            },
        )
    }

    Scaffold(
        containerColor = Obsidian950,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = PurpleCardElevated,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("batch_queue_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_dashboard),
                                tint = Gold300,
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.batch_queue_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${state.totalCount} queued • ${state.completedCount} done • Background Service",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccessDark,
                            )
                        }
                    }

                    if (state.isRunning) {
                        Surface(
                            color = EmeraldTintDark,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = EmeraldSuccessDark,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${(state.overallProgress * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccessDark,
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = PurpleCardElevated,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isRunning) {
                        Button(
                            onClick = onCancelQueue,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonErrorDark,
                                contentColor = PureWhite,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("batch_queue_stop_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.batch_queue_stop_btn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Button(
                            onClick = startBatchWithNotificationPermission,
                            enabled = state.pendingCount > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Obsidian950,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("batch_queue_start_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.batch_queue_start_btn, state.pendingCount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("batch_auto_queue_screen"),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PurpleDeepBgTop, Obsidian950, PurpleDeepBgBottom)
                    )
                )
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero Add Videos / URL Card
                item {
                    Surface(
                        color = PurpleCardSurface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.batch_queue_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )

                            val hwGpuLabel = remember {
                                com.example.data.AvSyncClock.formatFriendlyGpuLabel(
                                    com.example.data.AvSyncClock.detectHardwareVideoEncoderName()
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = if (state.config.zeroQuotaOfflineMode) EmeraldTintDark else PurpleTintDark,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        1.dp,
                                        if (state.config.zeroQuotaOfflineMode) {
                                            EmeraldSuccessDark.copy(alpha = 0.60f)
                                        } else {
                                            PurpleAccent300.copy(alpha = 0.55f)
                                        },
                                    ),
                                    modifier = Modifier.testTag("batch_queue_mode_badge"),
                                ) {
                                    Text(
                                        text = if (state.config.zeroQuotaOfflineMode) {
                                            stringResource(R.string.batch_queue_badge_zero_quota)
                                        } else {
                                            stringResource(R.string.batch_queue_badge_ai_mode)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.config.zeroQuotaOfflineMode) EmeraldSuccessDark else PurpleAccent300,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                Surface(
                                    color = Obsidian900,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = stringResource(R.string.gpu_sync_badge_label, hwGpuLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (state.thermalGuardBadge.isNotBlank()) {
                                Surface(
                                    color = Obsidian900.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("batch_queue_thermal_guard_badge"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = EmeraldSuccessDark,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "${stringResource(R.string.render_safety_guard_prefix)} ${state.thermalGuardBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccessDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        multiVideoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    enabled = !state.isRunning,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurpleAccent400,
                                        contentColor = PureWhite,
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_queue_pick_videos_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.batch_queue_pick_videos_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                OutlinedButton(
                                    onClick = { showMultiUrlDialog = true },
                                    enabled = !state.isRunning,
                                    border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.7f)),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_queue_add_urls_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = PurpleAccent300,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.batch_queue_add_urls_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PurpleAccent300,
                                    )
                                }

                                if (canAddCurrentInput) {
                                    OutlinedButton(
                                        onClick = onEnqueueCurrentInput,
                                        enabled = !state.isRunning,
                                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("batch_queue_add_current_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddLink,
                                            contentDescription = null,
                                            tint = Gold300,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = currentInputLabel?.take(22)
                                                ?: stringResource(R.string.batch_queue_add_current_btn),
                                            style = MaterialTheme.typography.labelLarge,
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

                // Resumable Pending Queue Banner (when queued items remain ready after restart or pause)
                val resumableCount = state.pendingCount
                if (!state.isRunning && resumableCount > 0 && state.items.any {
                        it.stageLabel.contains("Resume", ignoreCase = true) ||
                            it.stageLabel.contains("ပြန်ဆက်") ||
                            it.progress > 0f
                    }
                ) {
                    item {
                        Surface(
                            color = PurpleTintDark,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_queue_resume_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.batch_queue_resume_banner_title, resumableCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = startBatchWithNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Gold400,
                                        contentColor = Obsidian950,
                                    ),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_queue_resume_banner_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.batch_queue_resume_banner_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Thermal Cooldown Guard Banner (when cooling down between consecutive movies)
                if (state.cooldownRemainingSec > 0 && !state.cooldownBannerMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = GoldTintDark,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_queue_cooldown_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Thermostat,
                                    contentDescription = null,
                                    tint = Gold300,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = state.cooldownBannerMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }
                    }
                }

                // Live Background Progress Banner
                if (state.isRunning || backgroundExportState.isRunning || !state.lastCompletedSummary.isNullOrBlank()) {
                    item {
                        Surface(
                            color = if (state.isRunning) PurpleTintDark else EmeraldTintDark,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                1.dp,
                                if (state.isRunning) Gold400.copy(alpha = 0.7f) else EmeraldSuccessDark.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_queue_progress_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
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
                                            imageVector = if (state.isRunning) {
                                                Icons.Rounded.NotificationsActive
                                            } else {
                                                Icons.Rounded.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = if (state.isRunning) Gold400 else EmeraldSuccessDark,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (state.isRunning) {
                                                backgroundExportState.detail.ifBlank { state.statusSummary }
                                            } else {
                                                state.lastCompletedSummary ?: state.statusSummary
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "${(state.overallProgress * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.isRunning) Gold300 else EmeraldSuccessDark,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { state.overallProgress.coerceIn(0f, 1f) },
                                    color = if (state.isRunning) Gold400 else EmeraldSuccessDark,
                                    trackColor = Obsidian800,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                // Batch Settings & Live Viral Karaoke Style Card
                item {
                    BatchQueueConfigCard(
                        config = state.config,
                        enabled = !state.isRunning,
                        onUpdateConfig = onUpdateConfig,
                    )
                }

                // Queue Management Toolbar (Retry Failed / Clear Done)
                if (state.items.isNotEmpty() && !state.isRunning && (state.failedCount > 0 || state.completedCount > 0)) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.failedCount > 0) {
                                OutlinedButton(
                                    onClick = onRetryFailed,
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_queue_retry_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.batch_queue_retry_failed_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Gold300,
                                    )
                                }
                            }
                            if (state.completedCount > 0) {
                                OutlinedButton(
                                    onClick = onClearCompleted,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_queue_clear_done_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = Slate200,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.batch_queue_clear_done_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Slate200,
                                    )
                                }
                            }
                        }
                    }
                }

                // Empty State vs Items List
                if (state.items.isEmpty()) {
                    item {
                        Surface(
                            color = Obsidian900,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_queue_empty_state"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(PurpleTintDark),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.batch_queue_empty_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                                Text(
                                    text = stringResource(R.string.batch_queue_empty_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = state.items,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        BatchQueueItemCard(
                            index = index,
                            totalCount = state.items.size,
                            item = item,
                            canReorder = !state.isRunning,
                            onMoveUp = { onMoveItem(item.id, -1) },
                            onMoveDown = { onMoveItem(item.id, +1) },
                            onRemove = { onRemoveItem(item.id) },
                            onSaveToGallery = { onSaveItemToGallery(item.id) },
                            onCopySocialKit = { onCopySocialKit(item.id) },
                            onOpenInTimeline = { onOpenItemInTimeline(item.id) },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun BatchQueueConfigCard(
    config: BatchQueueConfig,
    enabled: Boolean,
    onUpdateConfig: ((BatchQueueConfig) -> BatchQueueConfig) -> Unit,
) {
    val previewStyle = remember(config.karaokePreset) {
        AnimatedCaptionEngine.applyCapCutPreset(SubtitleStyleConfig(), config.karaokePreset)
    }
    val previewFont = remember(previewStyle.font) {
        FontFamily(Font(previewStyle.font.fontResId))
    }

    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_queue_config_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_zero_quota),
                checked = config.zeroQuotaOfflineMode,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(zeroQuotaOfflineMode = checked) } },
                testTag = "batch_config_zero_quota_switch",
            )
            Text(
                text = stringResource(R.string.batch_queue_config_zero_quota_hint),
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldSuccessDark.copy(alpha = 0.90f),
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_auto_retry),
                checked = config.autoRetryTransientOnce,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoRetryTransientOnce = checked) } },
                testTag = "batch_config_auto_retry_switch",
            )

            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_karaoke),
                checked = config.burnKaraokeSubtitles,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(burnKaraokeSubtitles = checked) } },
                testTag = "batch_config_karaoke_switch",
            )

            if (config.burnKaraokeSubtitles) {
                CapCutLiveSampleStage(
                    style = previewStyle,
                    fontFamily = previewFont,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CapCutCaptionPreset.entries
                        .filter { it != CapCutCaptionPreset.MYANMAR_CLASSIC }
                        .forEach { preset ->
                            val selected = config.karaokePreset == preset
                            Surface(
                                color = if (selected) PurpleTintDark else Obsidian950,
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) Color(preset.previewAccentArgb) else PurpleBorder,
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = enabled) {
                                        onUpdateConfig { it.copy(karaokePreset = preset) }
                                    }
                                    .testTag("batch_karaoke_preset_${preset.name}"),
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(preset.previewAccentArgb) else Slate200,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                }
            }

            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_climax),
                checked = config.autoClimaxIntro,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoClimaxIntro = checked) } },
                testTag = "batch_config_climax_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_kenburns),
                checked = config.autoKenBurnsZoom,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoKenBurnsZoom = checked) } },
                testTag = "batch_config_kenburns_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_hardsub),
                checked = config.autoDetectHardsub,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoDetectHardsub = checked) } },
                testTag = "batch_config_hardsub_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_autosave),
                checked = config.autoSaveToGallery,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoSaveToGallery = checked) } },
                testTag = "batch_config_autosave_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_thermal_cooldown),
                checked = config.thermalSafeInterJobCooldown,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(thermalSafeInterJobCooldown = checked) } },
                testTag = "batch_config_thermal_cooldown_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_auto_thumb),
                checked = config.autoExportThumbnailCover,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoExportThumbnailCover = checked) } },
                testTag = "batch_config_auto_thumb_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_auto_social),
                checked = config.autoGenerateSocialKit,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoGenerateSocialKit = checked) } },
                testTag = "batch_config_auto_social_switch",
            )
            BatchToggleRow(
                label = stringResource(R.string.batch_queue_config_auto_split, config.splitPartDurationSec),
                checked = config.autoSplitPartsEnabled,
                enabled = enabled,
                onCheckedChange = { checked -> onUpdateConfig { it.copy(autoSplitPartsEnabled = checked) } },
                testTag = "batch_config_auto_split_switch",
            )
            if (config.autoSplitPartsEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(60, 90, 180).forEach { sec ->
                        val selected = config.splitPartDurationSec == sec
                        Surface(
                            color = if (selected) GoldTintDark else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) Gold400 else PurpleBorder,
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = enabled) {
                                    onUpdateConfig { it.copy(splitPartDurationSec = sec) }
                                }
                                .testTag("batch_split_duration_${sec}"),
                        ) {
                            Text(
                                text = if (sec >= 60 && sec % 60 == 0) "${sec / 60}m Parts" else "${sec}s Parts",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Gold300 else Slate200,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = Slate200,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Obsidian950,
                checkedTrackColor = Gold400,
                uncheckedTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchQueueItemCard(
    index: Int,
    totalCount: Int,
    item: BatchQueueItem,
    canReorder: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onSaveToGallery: () -> Unit,
    onCopySocialKit: () -> Unit,
    onOpenInTimeline: () -> Unit,
) {
    val borderColor = when (item.status) {
        BatchQueueItemStatus.PROCESSING -> Gold400.copy(alpha = 0.85f)
        BatchQueueItemStatus.COMPLETED -> EmeraldSuccessDark.copy(alpha = 0.65f)
        BatchQueueItemStatus.FAILED -> CrimsonErrorDark.copy(alpha = 0.7f)
        else -> PurpleBorder
    }

    Surface(
        color = PurpleCardSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_queue_item_${index}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (item.status) {
                                BatchQueueItemStatus.COMPLETED -> EmeraldTintDark
                                BatchQueueItemStatus.FAILED -> CrimsonTintDark
                                BatchQueueItemStatus.PROCESSING -> GoldTintDark
                                else -> PurpleTintDark
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            item.status == BatchQueueItemStatus.COMPLETED -> Icons.Rounded.CheckCircle
                            item.status == BatchQueueItemStatus.FAILED -> Icons.Rounded.ErrorOutline
                            item.sourceKind == BatchQueueSourceKind.VIDEO_URL -> Icons.Rounded.Link
                            else -> Icons.Rounded.Movie
                        },
                        contentDescription = null,
                        tint = when (item.status) {
                            BatchQueueItemStatus.COMPLETED -> EmeraldSuccessDark
                            BatchQueueItemStatus.FAILED -> CrimsonErrorDark
                            BatchQueueItemStatus.PROCESSING -> Gold400
                            else -> PurpleAccent300
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${index + 1}. ${item.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val durationPart = if (item.durationMs > 0L) {
                        "${SrtFormatter.formatDurationReadable(item.durationMs)} • "
                    } else {
                        ""
                    }
                    Text(
                        text = "$durationPart${item.stageLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = when (item.status) {
                            BatchQueueItemStatus.COMPLETED -> EmeraldSuccessDark
                            BatchQueueItemStatus.FAILED -> CrimsonErrorDark
                            BatchQueueItemStatus.PROCESSING -> Gold300
                            else -> Slate400
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.hasAttachedScript) {
                        Surface(
                            color = EmeraldTintDark.copy(alpha = 0.72f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.50f)),
                        ) {
                            Text(
                                text = stringResource(R.string.batch_queue_badge_srt_attached),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (canReorder && item.status == BatchQueueItemStatus.PENDING) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (index > 0) {
                            IconButton(
                                onClick = onMoveUp,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move Up",
                                    tint = Slate200,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (index < totalCount - 1) {
                            IconButton(
                                onClick = onMoveDown,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move Down",
                                    tint = Slate200,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove",
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (item.status == BatchQueueItemStatus.PROCESSING) {
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    color = Gold400,
                    trackColor = Obsidian800,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!item.errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonTintDark,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonErrorDark,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            if (item.status == BatchQueueItemStatus.COMPLETED) {
                if (item.thumbnailPath != null || item.splitPartCount > 0) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (item.thumbnailPath != null) {
                            Surface(
                                color = PurpleTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.batch_queue_badge_cover_ready),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PurpleAccent300,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (item.splitPartCount > 0) {
                            Surface(
                                color = GoldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.batch_queue_badge_parts_ready, item.splitPartCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
                    if (!item.exportedMp4Path.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onSaveToGallery,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SaveAlt,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (item.savedToGallery) "Saved ✓" else stringResource(R.string.save_to_gallery_btn),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccessDark,
                            )
                        }
                    }

                    if (!item.socialKitCopyText.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onCopySocialKit,
                            border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("batch_queue_copy_social_${index}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = PurpleAccent300,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.batch_queue_copy_social_btn),
                                style = MaterialTheme.typography.labelMedium,
                                color = PurpleAccent300,
                            )
                        }
                    }

                    TextButton(
                        onClick = onOpenInTimeline,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoSettings,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.timeline_editor_open_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                }
            }
        }
    }
}
