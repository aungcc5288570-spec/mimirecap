package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppLanguage
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.ui.components.DashboardBottomNavBar
import com.example.ui.components.HeaderBanner
import com.example.ui.components.ProjectsTab
import com.example.ui.components.ToolsDirectoryTab
import com.example.ui.components.WalletTab
import com.example.ui.components.WatchlistBottomSheet
import com.example.ui.components.toolIcon
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate400

@Composable
fun MiniRecapScreen(
    viewModel: MiniRecapViewModel = viewModel(),
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val watchlistNotes by viewModel.watchlistNotes.collectAsStateWithLifecycle()
    val savedDrafts by viewModel.savedDrafts.collectAsStateWithLifecycle()
    val apiKeyState by viewModel.apiKeyState.collectAsStateWithLifecycle()
    val batchQueueState by viewModel.batchQueueState.collectAsStateWithLifecycle()

    var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }

    val copyToClipboard: (String) -> Unit = { scriptText ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Mini Recap", scriptText))
        viewModel.notifyCopied()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = activeTool != null && selectedTab == DashboardTab.HOME) {
        viewModel.closeToolWorkspace()
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            DashboardBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    viewModel.selectTab(tab)
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PurpleDeepBgTop,
                            PurpleDeepBgMid,
                            PurpleDeepBgBottom,
                        )
                    )
                )
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeaderBanner(
                    selectedServer = selectedServer,
                    appLanguage = appLanguage,
                    onSelectServer = viewModel::selectServer,
                    onToggleLanguage = viewModel::setLanguage,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (batchQueueState.isRunning) {
                            Surface(
                                color = PurpleCardElevated,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = viewModel::openBatchAutoQueue)
                                    .testTag("global_batch_queue_banner"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.batch_queue_banner_running,
                                                batchQueueState.currentItemIndex.coerceAtLeast(1),
                                                batchQueueState.totalCount.coerceAtLeast(1),
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { batchQueueState.overallProgress.coerceIn(0f, 1f) },
                                        color = Gold400,
                                        trackColor = PurpleTintDark,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        when (selectedTab) {
                            DashboardTab.HOME -> {
                                val currentTool = activeTool
                                if (currentTool == null) {
                                    DashboardHomeHost(
                                        viewModel = viewModel,
                                        appLanguage = appLanguage,
                                        savedDrafts = savedDrafts,
                                    )
                                } else {
                                    ActiveToolHeaderBar(
                                        tool = currentTool,
                                        appLanguage = appLanguage,
                                        onBackClick = viewModel::closeToolWorkspace,
                                    )

                                    UploadSectionHost(viewModel = viewModel)

                                    ResultSectionHost(
                                        viewModel = viewModel,
                                        watchlistCount = watchlistNotes.size,
                                        onCopyScript = copyToClipboard,
                                        onOpenWatchlist = { showWatchlistSheet = true },
                                    )
                                }
                            }

                            DashboardTab.TOOLS -> {
                                val savedLongVideos by viewModel.savedLongVideoSessions.collectAsStateWithLifecycle()
                                ToolsDirectoryTab(
                                    appLanguage = appLanguage,
                                    onSelectTool = viewModel::openTool,
                                    onOpenEpisodeSplitter = viewModel::openEpisodeSplitter,
                                    onOpenViralPreCheck = viewModel::openViralPreCheck,
                                    onOpenBatchAutoQueue = viewModel::openBatchAutoQueue,
                                    onOpenVideoSearch = viewModel::openVideoSearch,
                                    onOpenAiPeakCut = viewModel::openAiPeakCutFlow,
                                    onOpenTextToVoice = viewModel::openTextToVoiceQuickTool,
                                    onOpenManualAi = { viewModel.openManualGeminiTranslate(allowStandaloneIfEmpty = true) },
                                    onOpenComicPdfRecap = viewModel::openComicPdfQuickTool,
                                    savedLongVideoSessions = savedLongVideos,
                                    onResumeLongVideoSession = viewModel::openSavedLongVideoSession,
                                )
                            }

                            DashboardTab.WALLET -> {
                                WalletTab(
                                    selectedServer = selectedServer,
                                    watchlistCount = watchlistNotes.size,
                                    appLanguage = appLanguage,
                                    onSwitchToTools = { viewModel.selectTab(DashboardTab.TOOLS) },
                                    apiKeyState = apiKeyState,
                                    onSelectGeminiModel = viewModel::selectGeminiModel,
                                    onSaveGeminiKeySlot = viewModel::saveLocalGeminiKeyAtSlot,
                                    onClearGeminiKeySlot = viewModel::clearLocalGeminiKeyAtSlot,
                                    onSelectGeminiSlot = viewModel::selectActiveGeminiSlot,
                                    onResetGeminiLimits = viewModel::resetGeminiKeyLimits,
                                    onToggleGeminiQuotaSaver = viewModel::toggleGeminiQuotaSaver,
                                    onSaveCustomRelayUrl = viewModel::saveCustomGeminiRelayUrl,
                                    onToggleAutoRelayOnGeoBlock = viewModel::toggleAutoRelayOnGeoBlock,
                                    onTogglePreferRelayFirst = viewModel::togglePreferRelayFirst,
                                    onSaveLocalLlmEndpointUrl = viewModel::saveLocalLlmEndpointUrl,
                                    onOpenFullApiSettings = { viewModel.selectTab(DashboardTab.ACCOUNT) },
                                )
                            }

                            DashboardTab.PROJECTS -> {
                                ProjectsTab(
                                    notes = watchlistNotes,
                                    onCopySummary = copyToClipboard,
                                    onDeleteNote = viewModel::deleteWatchlistNote,
                                    drafts = savedDrafts,
                                    onResumeDraft = viewModel::resumeProjectDraft,
                                    onDeleteDraft = viewModel::deleteProjectDraft,
                                )
                            }

                            DashboardTab.ACCOUNT -> {
                                AccountTabHost(
                                    viewModel = viewModel,
                                    selectedServer = selectedServer,
                                    appLanguage = appLanguage,
                                    watchlistCount = watchlistNotes.size,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }

        if (showWatchlistSheet) {
            WatchlistBottomSheet(
                notes = watchlistNotes,
                onDismiss = { showWatchlistSheet = false },
                onCopySummary = copyToClipboard,
                onDeleteNote = viewModel::deleteWatchlistNote,
            )
        }

        FullScreenOverlaysHost(viewModel = viewModel)

        AppUpdateOverlayHost(viewModel = viewModel)
    }
}

@Composable
private fun ActiveToolHeaderBar(
    tool: DashboardTool,
    appLanguage: AppLanguage,
    onBackClick: () -> Unit,
) {
    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_tool_header"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(PurpleTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = toolIcon(tool),
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = if (appLanguage == AppLanguage.MM) tool.subtitleMm else tool.subtitleEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            TextButton(
                onClick = onBackClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_to_dashboard_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = Gold300,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (appLanguage == AppLanguage.MM) {
                        stringResource(R.string.back_to_dashboard)
                    } else {
                        stringResource(R.string.tool_workspace_back_en)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold300,
                )
            }
        }
    }
}
