package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ApiKeyConfigState
import com.example.data.ApiKeySource
import com.example.data.AssemblyKeySlot
import com.example.data.AssemblyKeySlotStatus
import com.example.data.GeminiApiKeyValidator
import com.example.data.GeminiKeySlot
import com.example.data.GeminiKeySlotStatus
import com.example.data.GeminiModelOption
import com.example.data.GeminiRelayRouter
import com.example.data.NaraVoiceDownloadState
import com.example.data.WatchlistNoteEntity
import com.example.model.AppLanguage
import com.example.model.AppUpdateUiState
import com.example.model.AutoDisclaimerConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.ChannelStylePreset
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.ElevenLabsModelOption
import com.example.model.GeminiTtsModelOption
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.ProjectDraft
import com.example.model.SavedLongVideoSession
import com.example.model.VoiceCloneUiState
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
fun DashboardBottomNavBar(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        Triple(DashboardTab.HOME, R.string.nav_home, Icons.Rounded.Home),
        Triple(DashboardTab.TOOLS, R.string.nav_tools, Icons.Rounded.GridView),
        Triple(DashboardTab.WALLET, R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet),
        Triple(DashboardTab.PROJECTS, R.string.nav_projects, Icons.Rounded.FolderSpecial),
        Triple(DashboardTab.ACCOUNT, R.string.nav_account, Icons.Rounded.Person),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = PurpleBorder.copy(alpha = 0.85f), thickness = 1.dp)
        NavigationBar(
            containerColor = Obsidian950,
            contentColor = PureWhite,
            windowInsets = WindowInsets.navigationBars,
        ) {
            tabs.forEach { (tab, labelRes, icon) ->
                val selected = selectedTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(labelRes),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Gold300,
                        selectedTextColor = Gold300,
                        indicatorColor = PurpleTintDark,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400,
                    ),
                    modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
fun ToolsDirectoryTab(
    appLanguage: AppLanguage,
    onSelectTool: (DashboardTool) -> Unit,
    onOpenEpisodeSplitter: () -> Unit = {},
    onOpenViralPreCheck: () -> Unit = {},
    onOpenBatchAutoQueue: () -> Unit = {},
    onOpenVideoSearch: () -> Unit = {},
    onOpenAiPeakCut: () -> Unit = {},
    onOpenTextToVoice: () -> Unit = { onSelectTool(DashboardTool.DUBBING) },
    onOpenManualAi: () -> Unit = {},
    onOpenComicPdfRecap: () -> Unit = {},
    savedLongVideoSessions: List<SavedLongVideoSession> = emptyList(),
    onResumeLongVideoSession: (SavedLongVideoSession) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tab_content_tools"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = if (appLanguage == AppLanguage.MM) "AI Creative Tools" else "All Creative Tools",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )
        Text(
            text = if (appLanguage == AppLanguage.MM) {
                "ဗီဒီယို၊ အသံနှင့် စာတန်းထိုး Tool ၈ မျိုးလုံးကို တစ်နေရာတည်းမှ အသုံးပြုနိုင်ပါသည်"
            } else {
                "Access all 8 video, audio, dubbing, and subtitle generation tools"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
        )

        QuickToolsGridSection(
            onOpenVideoSearch = onOpenVideoSearch,
            onOpenDownload = { onSelectTool(DashboardTool.DOWNLOAD) },
            onOpenAiPeakCut = onOpenAiPeakCut,
            onOpenEpisodeSplitter = onOpenEpisodeSplitter,
            onOpenSrtStudio = { onSelectTool(DashboardTool.SRT) },
            onOpenTextToVoice = onOpenTextToVoice,
            onOpenManualAi = onOpenManualAi,
            onOpenComicPdfRecap = onOpenComicPdfRecap,
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PurpleCardElevated,
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenEpisodeSplitter)
                .testTag("tools_tab_episode_splitter_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = stringResource(R.string.splitter_studio_title),
                        tint = Gold400,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.splitter_studio_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    Text(
                        text = stringResource(R.string.splitter_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PurpleCardElevated,
            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenViralPreCheck)
                .testTag("tools_tab_viral_precheck_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                        contentDescription = stringResource(R.string.precheck_studio_title),
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.precheck_studio_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                    )
                    Text(
                        text = stringResource(R.string.precheck_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = EmeraldSuccessDark,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PurpleCardElevated,
            border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onOpenBatchAutoQueue)
                .testTag("tools_tab_batch_queue_card"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PurpleTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = stringResource(R.string.batch_queue_title),
                        tint = Gold400,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.batch_queue_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    Text(
                        text = stringResource(R.string.batch_queue_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        DashboardTool.entries.forEach { tool ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = PurpleCardSurface,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectTool(tool) }
                    .testTag("tools_tab_item_${tool.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PurpleTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = toolIcon(tool),
                            contentDescription = tool.title,
                            tint = Gold400,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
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

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        val resumableSessions = savedLongVideoSessions.filter { it.hasRemainingParts }.take(3)
        if (resumableSessions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                resumableSessions.forEach { session ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PurpleTintDark.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onResumeLongVideoSession(session) }
                            .testTag("tools_resume_long_video_${session.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.tools_resume_long_video_pill, session.title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WalletTab(
    selectedServer: String,
    watchlistCount: Int,
    appLanguage: AppLanguage,
    onSwitchToTools: () -> Unit,
    apiKeyState: ApiKeyConfigState = ApiKeyConfigState(),
    onSelectGeminiModel: (GeminiModelOption) -> Unit = {},
    onSaveGeminiKeySlot: (Int, String) -> Unit = { _, _ -> },
    onClearGeminiKeySlot: (Int) -> Unit = {},
    onSelectGeminiSlot: (Int) -> Unit = {},
    onResetGeminiLimits: () -> Unit = {},
    onToggleGeminiQuotaSaver: (Boolean) -> Unit = {},
    onSaveCustomRelayUrl: (String) -> Boolean = { true },
    onToggleAutoRelayOnGeoBlock: (Boolean) -> Unit = {},
    onTogglePreferRelayFirst: (Boolean) -> Unit = {},
    onSaveLocalLlmEndpointUrl: (String) -> Boolean = { true },
    onOpenFullApiSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tab_content_wallet"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.wallet_title_mm),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(
                    Brush.linearGradient(
                        colors = listOf(PurpleTintDark, PurpleCardElevated, GoldTintDark)
                    )
                ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.wallet_balance_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold300,
                    )
                    Surface(
                        color = Obsidian950.copy(alpha = 0.6f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = selectedServer,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccessDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = "Unlimited Studio Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = Obsidian950.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.wallet_server_tier),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$selectedServer • Online",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                    }

                    Surface(
                        color = Obsidian950.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Saved Watchlist",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$watchlistCount Notes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                        }
                    }
                }
            }
        }

        // Dedicated 7-Slot Gemini Key Pool + AssemblyAI 6-Key Status inside Wallet Tab
        WalletGeminiPoolCard(
            apiKeyState = apiKeyState,
            onSelectGeminiModel = onSelectGeminiModel,
            onSaveGeminiKeySlot = onSaveGeminiKeySlot,
            onClearGeminiKeySlot = onClearGeminiKeySlot,
            onSelectGeminiSlot = onSelectGeminiSlot,
            onResetGeminiLimits = onResetGeminiLimits,
            onToggleGeminiQuotaSaver = onToggleGeminiQuotaSaver,
            onSaveCustomRelayUrl = onSaveCustomRelayUrl,
            onToggleAutoRelayOnGeoBlock = onToggleAutoRelayOnGeoBlock,
            onTogglePreferRelayFirst = onTogglePreferRelayFirst,
            onSaveLocalLlmEndpointUrl = onSaveLocalLlmEndpointUrl,
            onOpenFullApiSettings = onOpenFullApiSettings,
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PurpleCardSurface,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onSwitchToTools),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (appLanguage == AppLanguage.MM) "Tool အသစ်တစ်ခု စတင်အသုံးပြုမယ်" else "Launch a Creative Tool",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = if (appLanguage == AppLanguage.MM) "Recap, Dubbing, SRT နှင့် သတင်း ဗီဒီယို" else "Recap, Dubbing, SRT, and News Video",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Gold400,
                )
            }
        }
    }
}

@Composable
private fun WalletGeminiPoolCard(
    apiKeyState: ApiKeyConfigState,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onSaveGeminiKeySlot: (Int, String) -> Unit,
    onClearGeminiKeySlot: (Int) -> Unit,
    onSelectGeminiSlot: (Int) -> Unit,
    onResetGeminiLimits: () -> Unit,
    onToggleGeminiQuotaSaver: (Boolean) -> Unit,
    onSaveCustomRelayUrl: (String) -> Boolean = { true },
    onToggleAutoRelayOnGeoBlock: (Boolean) -> Unit = {},
    onTogglePreferRelayFirst: (Boolean) -> Unit = {},
    onSaveLocalLlmEndpointUrl: (String) -> Boolean = { true },
    onOpenFullApiSettings: () -> Unit,
) {
    var feedbackMsg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_gemini_key_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.wallet_gemini_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
            }
            Text(
                text = stringResource(R.string.wallet_gemini_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            // Gemini Model Selector (Flash 2.5 / Pro 2.5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GeminiModelOption.entries.forEach { option ->
                    val active = apiKeyState.geminiModel == option
                    Surface(
                        color = if (active) PurpleTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectGeminiModel(option) }
                            .testTag("wallet_gemini_model_${option.name}"),
                    ) {
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) PureWhite else Slate400,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (apiKeyState.readyGeminiSlotCount == 0 && apiKeyState.geminiSource == ApiKeySource.NONE) {
                Surface(
                    color = EmeraldTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_gemini_missing_banner"),
                ) {
                    Text(
                        text = stringResource(R.string.builtin_ai_ready_banner),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            feedbackMsg?.let { (message, isSuccess) ->
                Surface(
                    color = if (isSuccess) EmeraldTintDark else PurpleCardElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (isSuccess) EmeraldSuccessDark.copy(alpha = 0.55f) else Gold400.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSuccess) EmeraldSuccessDark else Gold300,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            GeminiMultiKeyPoolSection(
                apiKeyState = apiKeyState,
                tagPrefix = "wallet_",
                onSaveSlot = onSaveGeminiKeySlot,
                onClearSlot = onClearGeminiKeySlot,
                onSelectActiveSlot = onSelectGeminiSlot,
                onResetLimits = onResetGeminiLimits,
                onToggleQuotaSaver = onToggleGeminiQuotaSaver,
                onSaveCustomRelayUrl = onSaveCustomRelayUrl,
                onToggleAutoRelayOnGeoBlock = onToggleAutoRelayOnGeoBlock,
                onTogglePreferRelayFirst = onTogglePreferRelayFirst,
                onSaveLocalLlmEndpointUrl = onSaveLocalLlmEndpointUrl,
                onFeedback = { msg, success -> feedbackMsg = msg to success },
            )

            // Compact 6-Slot AssemblyAI Speech-to-Text Status Strip + Jump to Full Settings
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_assembly_summary_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.wallet_assembly_summary_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(
                            R.string.wallet_assembly_summary_subtitle,
                            apiKeyState.readyAssemblySlotCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                    androidx.compose.material3.TextButton(
                        onClick = onOpenFullApiSettings,
                        modifier = Modifier
                            .align(Alignment.End)
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_open_full_api_settings_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.wallet_open_full_api_settings),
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

@Composable
fun ProjectsTab(
    notes: List<WatchlistNoteEntity>,
    onCopySummary: (String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    drafts: List<ProjectDraft> = emptyList(),
    onResumeDraft: (ProjectDraft) -> Unit = {},
    onDeleteDraft: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tab_content_projects"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_projects),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )
        Text(
            text = stringResource(R.string.projects_subtitle_mm),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
        )

        ProjectDraftsSection(
            drafts = drafts,
            onResumeDraft = onResumeDraft,
            onDeleteDraft = onDeleteDraft,
        )

        WatchlistSection(
            notes = notes,
            onCopySummary = onCopySummary,
            onDeleteNote = onDeleteNote,
        )
    }
}

@Composable
fun AccountTab(
    selectedServer: String,
    appLanguage: AppLanguage,
    selectedVoice: BurmeseVoiceProfile,
    watchlistCount: Int,
    apiKeyState: ApiKeyConfigState,
    disclaimerConfig: AutoDisclaimerConfig = AutoDisclaimerConfig(),
    onSelectServer: (String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectVoice: (BurmeseVoiceProfile) -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit = {},
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onSaveGeminiKeySlot: (Int, String) -> Unit = { slotIdx, key ->
        if (slotIdx == 0) onSaveApiKey(key)
    },
    onClearGeminiKeySlot: (Int) -> Unit = { slotIdx ->
        if (slotIdx == 0) onClearApiKey()
    },
    onSelectGeminiSlot: (Int) -> Unit = {},
    onResetGeminiLimits: () -> Unit = {},
    onToggleGeminiQuotaSaver: (Boolean) -> Unit = {},
    onSaveCustomRelayUrl: (String) -> Boolean = { true },
    onToggleAutoRelayOnGeoBlock: (Boolean) -> Unit = {},
    onTogglePreferRelayFirst: (Boolean) -> Unit = {},
    onSaveLocalLlmEndpointUrl: (String) -> Boolean = { true },
    onSaveAssemblyKey: (String) -> Unit = {},
    onClearAssemblyKey: () -> Unit = {},
    onSaveAssemblyKeySlot: (Int, String) -> Unit = { slotIdx, key ->
        if (slotIdx == 0) onSaveAssemblyKey(key)
    },
    onClearAssemblyKeySlot: (Int) -> Unit = { slotIdx ->
        if (slotIdx == 0) onClearAssemblyKey()
    },
    onSelectAssemblySlot: (Int) -> Unit = {},
    onResetAssemblyLimits: () -> Unit = {},
    onToggleDisclaimer: (Boolean) -> Unit = {},
    onUpdateDisclaimerText: (String) -> Unit = {},
    onResetDisclaimer: () -> Unit = {},
    neuralVoiceConfig: NeuralVoiceConfig = NeuralVoiceConfig(),
    voiceCloneState: VoiceCloneUiState = VoiceCloneUiState.Idle,
    onSelectNeuralVoiceEngine: (NeuralVoiceEngineType) -> Unit = {},
    onSaveAzureVoiceCredentials: (String, String) -> Unit = { _, _ -> },
    onClearAzureVoiceCredentials: () -> Unit = {},
    onSaveElevenLabsKey: (String) -> Unit = {},
    onClearElevenLabsKey: () -> Unit = {},
    onSelectElevenLabsModel: (ElevenLabsModelOption) -> Unit = {},
    onSelectElevenLabsVoice: (String) -> Unit = {},
    onPickCloneAudioSample: (String) -> Unit = {},
    onRemoveClonedVoice: (String) -> Unit = {},
    onSaveFishCredentials: (String, String) -> Unit = { _, _ -> },
    onClearFishCredentials: () -> Unit = {},
    onSaveOpenAiTtsKey: (String) -> Unit = {},
    onClearOpenAiTtsKey: () -> Unit = {},
    onUpdateOpenAiActingStyle: (String) -> Unit = {},
    onToggleNeuralAutoFallback: (Boolean) -> Unit = {},
    onSelectEdgeVoice: (String) -> Unit = {},
    onActivateEdgeThihaForRecaps: (() -> Unit)? = null,
    onSelectGeminiTtsModel: (GeminiTtsModelOption) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    onUpdateGeminiActingStyle: (String) -> Unit = {},
    isPreviewSpeaking: Boolean = false,
    onPreviewVoice: () -> Unit = {},
    onApplyCreatorStoryPreset: () -> Unit = {},
    onCloneCreatorSampleVoice: (String) -> Unit = {},
    onUseCreatorSampleAsBgm: () -> Unit = {},
    onToggleVoiceCompressor: (Boolean) -> Unit = {},
    onVoiceCompressorStrengthChange: (Float) -> Unit = {},
    onToggleVoiceDeEsser: (Boolean) -> Unit = {},
    onVoiceDeEsserStrengthChange: (Float) -> Unit = {},
    onToggleVoiceReality: (Boolean) -> Unit = {},
    onBreathingRealismChange: (Float) -> Unit = {},
    onEmotionExpressivenessChange: (Float) -> Unit = {},
    onSelectEmotionPreset: (com.example.model.EmotionRealityPreset) -> Unit = {},
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onDownloadAllNaraVoices: () -> Unit = {},
    onDownloadNaraPair: (() -> Unit)? = null,
    onCancelNaraDownload: (String) -> Unit = {},
    onDeleteNaraVoice: (String) -> Unit = {},
    isMicCloneRecording: Boolean = false,
    micCloneElapsedSec: Int = 0,
    onStartMicCloneRecord: (String) -> Unit = {},
    onStopMicCloneRecord: (String) -> Unit = {},
    onCancelMicCloneRecord: () -> Unit = {},
    onSelectClonedVoiceForRecap: ((ClonedVoiceEntry) -> Unit)? = null,
    appUpdateState: AppUpdateUiState = AppUpdateUiState.Idle,
    isCheckingUpdate: Boolean = false,
    onCheckForUpdate: () -> Unit = {},
    channelPresets: List<ChannelStylePreset> = emptyList(),
    activeChannelPresetId: String? = null,
    onApplyChannelPreset: (String) -> Unit = {},
    onSaveChannelPreset: (String) -> Unit = {},
    onOverwriteChannelPreset: (String) -> Unit = {},
    onDeleteChannelPreset: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val servers = listOf(
        stringResource(R.string.server_1),
        stringResource(R.string.server_2),
        stringResource(R.string.server_3),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tab_content_account"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_account),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )
        Text(
            text = stringResource(R.string.account_subtitle_mm),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
        )

        // App Version & In-App Auto Update Check (Prominent at top of Settings/Account)
        val hasPendingUpdate = appUpdateState is AppUpdateUiState.Available ||
            appUpdateState is AppUpdateUiState.Dismissed ||
            appUpdateState is AppUpdateUiState.ReadyToInstall
        val updateStatusText = when (appUpdateState) {
            is AppUpdateUiState.Checking -> stringResource(R.string.update_checking_msg)
            is AppUpdateUiState.Available -> stringResource(
                R.string.update_available_status,
                appUpdateState.release.displayVersion,
            )
            is AppUpdateUiState.Dismissed -> stringResource(
                R.string.update_available_status,
                appUpdateState.release.displayVersion,
            )
            is AppUpdateUiState.Downloading -> stringResource(
                R.string.update_downloading_pct,
                appUpdateState.progressPercent,
            )
            is AppUpdateUiState.ReadyToInstall -> stringResource(R.string.update_ready_install_hint)
            is AppUpdateUiState.UpToDate -> if (appUpdateState.noReleasesPublished) {
                stringResource(R.string.update_no_releases_up_to_date_msg)
            } else {
                stringResource(
                    R.string.update_up_to_date_msg,
                    appUpdateState.latestTagName,
                )
            }
            is AppUpdateUiState.CheckFailed -> stringResource(
                R.string.update_check_error_toast,
                appUpdateState.message,
            )
            is AppUpdateUiState.Error -> appUpdateState.message
            AppUpdateUiState.Idle -> stringResource(R.string.update_direct_install_note)
        }
        val updateStatusColor = when (appUpdateState) {
            is AppUpdateUiState.Available,
            is AppUpdateUiState.Dismissed,
            is AppUpdateUiState.ReadyToInstall,
            -> Gold300
            is AppUpdateUiState.UpToDate -> EmeraldSuccessDark
            is AppUpdateUiState.CheckFailed,
            is AppUpdateUiState.Error,
            -> CrimsonErrorDark
            else -> Slate400
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (hasPendingUpdate) PurpleCardElevated else PurpleCardSurface,
            border = BorderStroke(
                width = if (hasPendingUpdate) 1.2.dp else 1.dp,
                color = if (hasPendingUpdate) Gold400.copy(alpha = 0.7f) else PurpleBorder,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("account_app_update_card"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.update_card_version_label,
                                stringResource(R.string.app_name),
                                BuildConfig.VERSION_NAME,
                                BuildConfig.VERSION_CODE,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                    Text(
                        text = updateStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = updateStatusColor,
                        modifier = Modifier.testTag("account_app_update_status"),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = onCheckForUpdate,
                    enabled = !isCheckingUpdate,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("check_app_update_button"),
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            color = Gold300,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(15.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.update_check_btn),
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.update_check_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold300,
                    )
                }
            }
        }

        // Server preference card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardSurface,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Dns, contentDescription = null, tint = Gold400, modifier = Modifier.size(18.dp))
                    Text(
                        text = "AI Processing Server",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    servers.forEach { server ->
                        val active = server == selectedServer
                        Surface(
                            color = if (active) GoldTintDark else PurpleCardElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectServer(server) },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = server,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Gold300 else Slate400,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Language & Default Voice card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardSurface,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = PurpleAccent300, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Interface Language",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val active = lang == appLanguage
                        Surface(
                            color = if (active) PurpleTintDark else PurpleCardElevated,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectLanguage(lang) },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = if (lang == AppLanguage.MM) "မြန်မာ (MM)" else "English (EN)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) PureWhite else Slate400,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = PurpleBorder)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = Gold400, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.tts_voice_selector_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BurmeseVoiceProfile.entries.forEach { profile ->
                        val active = profile == selectedVoice
                        Surface(
                            color = if (active) GoldTintDark else PurpleCardElevated,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectVoice(profile) },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = profile.shortBurmeseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Gold300 else Slate400,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Slot Gemini Key Pool + 6-Slot AssemblyAI Pool Card
        MultiProviderApiKeyCard(
            apiKeyState = apiKeyState,
            onSelectGeminiModel = onSelectGeminiModel,
            onSaveGeminiKeySlot = onSaveGeminiKeySlot,
            onClearGeminiKeySlot = onClearGeminiKeySlot,
            onSelectGeminiSlot = onSelectGeminiSlot,
            onResetGeminiLimits = onResetGeminiLimits,
            onToggleGeminiQuotaSaver = onToggleGeminiQuotaSaver,
            onSaveCustomRelayUrl = onSaveCustomRelayUrl,
            onToggleAutoRelayOnGeoBlock = onToggleAutoRelayOnGeoBlock,
            onTogglePreferRelayFirst = onTogglePreferRelayFirst,
            onSaveLocalLlmEndpointUrl = onSaveLocalLlmEndpointUrl,
            onSaveAssemblyKey = onSaveAssemblyKey,
            onClearAssemblyKey = onClearAssemblyKey,
            onSaveAssemblyKeySlot = onSaveAssemblyKeySlot,
            onClearAssemblyKeySlot = onClearAssemblyKeySlot,
            onSelectAssemblySlot = onSelectAssemblySlot,
            onResetAssemblyLimits = onResetAssemblyLimits,
        )

        // Human-Like AI Voice & Instant Voice Clone Studio Keys
        NeuralVoiceAccountCard(
            config = neuralVoiceConfig,
            cloneState = voiceCloneState,
            onSelectEngine = onSelectNeuralVoiceEngine,
            onSaveAzureCredentials = onSaveAzureVoiceCredentials,
            onClearAzureCredentials = onClearAzureVoiceCredentials,
            onSaveElevenLabsKey = onSaveElevenLabsKey,
            onClearElevenLabsKey = onClearElevenLabsKey,
            onSelectElevenLabsModel = onSelectElevenLabsModel,
            onSelectElevenLabsVoice = onSelectElevenLabsVoice,
            onPickCloneAudioSample = onPickCloneAudioSample,
            onRemoveClonedVoice = onRemoveClonedVoice,
            onSaveFishCredentials = onSaveFishCredentials,
            onClearFishCredentials = onClearFishCredentials,
            onSaveOpenAiKey = onSaveOpenAiTtsKey,
            onClearOpenAiKey = onClearOpenAiTtsKey,
            onUpdateOpenAiStyle = onUpdateOpenAiActingStyle,
            onToggleAutoFallback = onToggleNeuralAutoFallback,
            onSelectEdgeVoice = onSelectEdgeVoice,
            onActivateEdgeThihaForRecaps = onActivateEdgeThihaForRecaps,
            onSelectGeminiTtsModel = onSelectGeminiTtsModel,
            onSelectGeminiVoice = onSelectGeminiVoice,
            onUpdateGeminiActingStyle = onUpdateGeminiActingStyle,
            isPreviewSpeaking = isPreviewSpeaking,
            onPreviewVoice = onPreviewVoice,
            onApplyCreatorStoryPreset = onApplyCreatorStoryPreset,
            onCloneCreatorSampleVoice = onCloneCreatorSampleVoice,
            onUseCreatorSampleAsBgm = onUseCreatorSampleAsBgm,
            onToggleVoiceCompressor = onToggleVoiceCompressor,
            onVoiceCompressorStrengthChange = onVoiceCompressorStrengthChange,
            onToggleVoiceDeEsser = onToggleVoiceDeEsser,
            onVoiceDeEsserStrengthChange = onVoiceDeEsserStrengthChange,
            onToggleVoiceReality = onToggleVoiceReality,
            onBreathingRealismChange = onBreathingRealismChange,
            onEmotionExpressivenessChange = onEmotionExpressivenessChange,
            onSelectEmotionPreset = onSelectEmotionPreset,
            onSelectPresetAndPreview = onSelectPresetAndPreview,
            naraDownloadStates = naraDownloadStates,
            onSelectNaraVoice = onSelectNaraVoice,
            onDownloadNaraVoice = onDownloadNaraVoice,
            onDownloadAllNaraVoices = onDownloadAllNaraVoices,
            onDownloadNaraPair = onDownloadNaraPair,
            onCancelNaraDownload = onCancelNaraDownload,
            onDeleteNaraVoice = onDeleteNaraVoice,
            isMicCloneRecording = isMicCloneRecording,
            micCloneElapsedSec = micCloneElapsedSec,
            onStartMicCloneRecord = onStartMicCloneRecord,
            onStopMicCloneRecord = onStopMicCloneRecord,
            onCancelMicCloneRecord = onCancelMicCloneRecord,
            onSelectClonedVoiceForRecap = onSelectClonedVoiceForRecap,
        )

        // Channel Style Preset Profiles (1-Tap Voice + BGM + Watermark + Subtitle + Shield)
        ChannelPresetManagerCard(
            presets = channelPresets,
            activePresetId = activeChannelPresetId,
            onApplyPreset = onApplyChannelPreset,
            onSavePreset = onSaveChannelPreset,
            onOverwritePreset = onOverwriteChannelPreset,
            onDeletePreset = onDeleteChannelPreset,
        )

        // Persistent Auto Disclaimer settings
        AutoDisclaimerCard(
            config = disclaimerConfig,
            onToggleEnabled = onToggleDisclaimer,
            onTextChange = onUpdateDisclaimerText,
            onResetDefault = onResetDisclaimer,
        )

        // Local Privacy & Watchlist Summary
        Surface(
            shape = MaterialTheme.shapes.large,
            color = PurpleCardSurface,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldSuccessDark,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${stringResource(R.string.account_privacy_title)} • $watchlistCount Saved",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.account_privacy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiProviderApiKeyCard(
    apiKeyState: ApiKeyConfigState,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onSaveGeminiKeySlot: (Int, String) -> Unit,
    onClearGeminiKeySlot: (Int) -> Unit,
    onSelectGeminiSlot: (Int) -> Unit,
    onResetGeminiLimits: () -> Unit,
    onToggleGeminiQuotaSaver: (Boolean) -> Unit,
    onSaveCustomRelayUrl: (String) -> Boolean = { true },
    onToggleAutoRelayOnGeoBlock: (Boolean) -> Unit = {},
    onTogglePreferRelayFirst: (Boolean) -> Unit = {},
    onSaveLocalLlmEndpointUrl: (String) -> Boolean = { true },
    onSaveAssemblyKey: (String) -> Unit,
    onClearAssemblyKey: () -> Unit,
    onSaveAssemblyKeySlot: (Int, String) -> Unit,
    onClearAssemblyKeySlot: (Int) -> Unit,
    onSelectAssemblySlot: (Int) -> Unit,
    onResetAssemblyLimits: () -> Unit,
) {
    var inlineFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val readyGeminiCount = apiKeyState.readyGeminiSlotCount
    val statusText = when {
        readyGeminiCount > 0 -> "Gemini $readyGeminiCount/7 Ready"
        apiKeyState.geminiSource == ApiKeySource.BUILD_CONFIG -> "Gemini Env (${apiKeyState.geminiMaskedPreview})"
        else -> stringResource(R.string.builtin_ai_pill_label)
    }
    val statusColor = when {
        readyGeminiCount > 0 -> EmeraldSuccessDark
        apiKeyState.geminiSource == ApiKeySource.BUILD_CONFIG -> Gold300
        else -> EmeraldSuccessDark
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("local_api_key_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.ai_provider_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Surface(
                    color = Obsidian950,
                    shape = CircleShape,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("api_key_source_badge"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.ai_provider_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            // Gemini Model Configuration (Flash 2.5 / Pro 2.5)
            Text(
                text = stringResource(R.string.ai_gemini_model_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GeminiModelOption.entries.forEach { option ->
                    val active = apiKeyState.geminiModel == option
                    Surface(
                        color = if (active) PurpleTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectGeminiModel(option) }
                            .testTag("gemini_model_${option.name}"),
                    ) {
                        Text(
                            text = option.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) PureWhite else Slate400,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (readyGeminiCount == 0 && apiKeyState.geminiSource == ApiKeySource.NONE) {
                Surface(
                    color = EmeraldTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_gemini_missing_banner"),
                ) {
                    Text(
                        text = stringResource(R.string.builtin_ai_ready_banner),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            // Inline confirmation feedback banner when saving, pasting, or clearing keys
            inlineFeedback?.let { (message, isSuccess) ->
                Surface(
                    color = if (isSuccess) EmeraldTintDark else PurpleCardElevated,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (isSuccess) EmeraldSuccessDark.copy(alpha = 0.55f) else Gold400.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_key_inline_confirmation"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isSuccess) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSuccess) EmeraldSuccessDark else Gold300,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            HorizontalDivider(color = PurpleBorder)

            // Dedicated 7-Slot Gemini API Key Pool (Round-Robin + Auto-Failover)
            GeminiMultiKeyPoolSection(
                apiKeyState = apiKeyState,
                tagPrefix = "",
                onSaveSlot = onSaveGeminiKeySlot,
                onClearSlot = onClearGeminiKeySlot,
                onSelectActiveSlot = onSelectGeminiSlot,
                onResetLimits = onResetGeminiLimits,
                onToggleQuotaSaver = onToggleGeminiQuotaSaver,
                onSaveCustomRelayUrl = onSaveCustomRelayUrl,
                onToggleAutoRelayOnGeoBlock = onToggleAutoRelayOnGeoBlock,
                onTogglePreferRelayFirst = onTogglePreferRelayFirst,
                onSaveLocalLlmEndpointUrl = onSaveLocalLlmEndpointUrl,
                onFeedback = { msg, success -> inlineFeedback = msg to success },
            )

            // Dedicated 6-Slot AssemblyAI Pool with Auto-Failover (Primary #1 + 5 Backup Keys)
            AssemblyMultiKeyPoolSection(
                apiKeyState = apiKeyState,
                onSaveSlot = { slotIdx, key ->
                    if (slotIdx == 0) onSaveAssemblyKey(key) else onSaveAssemblyKeySlot(slotIdx, key)
                },
                onClearSlot = { slotIdx ->
                    if (slotIdx == 0) onClearAssemblyKey() else onClearAssemblyKeySlot(slotIdx)
                },
                onSelectActiveSlot = onSelectAssemblySlot,
                onResetLimits = onResetAssemblyLimits,
                onFeedback = { msg, success -> inlineFeedback = msg to success },
            )
        }
    }
}

@Composable
private fun GeminiMultiKeyPoolSection(
    apiKeyState: ApiKeyConfigState,
    tagPrefix: String,
    onSaveSlot: (Int, String) -> Unit,
    onClearSlot: (Int) -> Unit,
    onSelectActiveSlot: (Int) -> Unit,
    onResetLimits: () -> Unit,
    onToggleQuotaSaver: (Boolean) -> Unit,
    onSaveCustomRelayUrl: (String) -> Boolean = { true },
    onToggleAutoRelayOnGeoBlock: (Boolean) -> Unit = {},
    onTogglePreferRelayFirst: (Boolean) -> Unit = {},
    onSaveLocalLlmEndpointUrl: (String) -> Boolean = { true },
    onFeedback: (String, Boolean) -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    val clipboardEmptyMsg = stringResource(R.string.ai_key_clipboard_empty)
    val keyClearedMsg = stringResource(R.string.ai_key_cleared_inline)
    val invalidFormatMsg = stringResource(R.string.err_gemini_key_invalid_format)
    val limitsResetMsg = stringResource(R.string.msg_gemini_limits_reset)

    val slots = apiKeyState.geminiSlots.ifEmpty {
        List(ApiKeyConfigState.TOTAL_GEMINI_SLOTS) { idx ->
            GeminiKeySlot(slotIndex = idx)
        }
    }

    val readyCount = slots.count {
        GeminiApiKeyValidator.isValid(it.key) && it.status != GeminiKeySlotStatus.LIMIT_REACHED
    }
    val configuredCount = slots.count { GeminiApiKeyValidator.isValid(it.key) }
    val hasLimited = slots.any { it.status == GeminiKeySlotStatus.LIMIT_REACHED }

    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (configuredCount > 0) Gold400.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}gemini_multi_key_pool_section"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.gemini_pool_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Surface(
                    color = if (readyCount > 0) EmeraldTintDark else PurpleCardElevated,
                    shape = CircleShape,
                ) {
                    Text(
                        text = if (configuredCount > 0) {
                            "Key #${apiKeyState.activeGeminiSlotIndex + 1} • $readyCount/${slots.size} Ready"
                        } else {
                            "0/${slots.size} Set"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (readyCount > 0) EmeraldSuccessDark else Slate400,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("${tagPrefix}gemini_pool_summary_badge"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.gemini_pool_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            // Gemini Key Quota Saver Mode Toggle Card
            Surface(
                color = if (apiKeyState.geminiQuotaSaverEnabled) EmeraldTintDark else PurpleCardSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (apiKeyState.geminiQuotaSaverEnabled) EmeraldSuccessDark.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}gemini_quota_saver_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.gemini_quota_saver_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (apiKeyState.geminiQuotaSaverEnabled) EmeraldSuccessDark else PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.gemini_quota_saver_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = apiKeyState.geminiQuotaSaverEnabled,
                        onCheckedChange = onToggleQuotaSaver,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = EmeraldSuccessDark,
                            uncheckedThumbColor = Slate400,
                            uncheckedTrackColor = PurpleCardElevated,
                        ),
                        modifier = Modifier.testTag("${tagPrefix}gemini_quota_saver_switch"),
                    )
                }
            }

            // System #5: Multi-Relay Geo-Block Bypass & Local Story LLM Settings
            var showRelayConfig by remember {
                mutableStateOf(apiKeyState.hasCustomRelayConfigured || apiKeyState.hasLocalLlmConfigured)
            }
            var relayDraft by remember(apiKeyState.customGeminiRelayUrl) {
                mutableStateOf(apiKeyState.customGeminiRelayUrl)
            }
            var localLlmDraft by remember(apiKeyState.localLlmEndpointUrl) {
                mutableStateOf(apiKeyState.localLlmEndpointUrl)
            }
            val relaySavedMsg = stringResource(R.string.msg_relay_url_saved)
            val relayInvalidMsg = stringResource(R.string.msg_relay_url_invalid)
            val relayClearedMsg = stringResource(R.string.msg_relay_url_cleared)
            val localLlmSavedMsg = stringResource(R.string.msg_local_llm_saved)
            val localLlmClearedMsg = stringResource(R.string.msg_local_llm_cleared)

            Surface(
                color = if (apiKeyState.hasCustomRelayConfigured || apiKeyState.hasLocalLlmConfigured) {
                    GoldTintDark.copy(alpha = 0.25f)
                } else {
                    PurpleCardSurface
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (apiKeyState.hasCustomRelayConfigured || apiKeyState.hasLocalLlmConfigured) {
                        Gold400.copy(alpha = 0.65f)
                    } else {
                        PurpleBorder
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}gemini_relay_config_card"),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { showRelayConfig = !showRelayConfig }
                            .testTag("${tagPrefix}gemini_relay_expand_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.relay_section_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                            Text(
                                text = when {
                                    apiKeyState.hasCustomRelayConfigured && apiKeyState.hasLocalLlmConfigured ->
                                        "Relay Active + Local LLM Ready"
                                    apiKeyState.hasCustomRelayConfigured ->
                                        "Custom Relay Configured (${apiKeyState.customGeminiRelayUrl})"
                                    apiKeyState.hasLocalLlmConfigured ->
                                        "Local LLM Endpoint Ready"
                                    else -> stringResource(R.string.relay_section_subtitle)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                                maxLines = if (showRelayConfig) 4 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = if (showRelayConfig) "▲" else "▼",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold300,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }

                    if (showRelayConfig) {
                        Text(
                            text = stringResource(R.string.relay_url_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        OutlinedTextField(
                            value = relayDraft,
                            onValueChange = { relayDraft = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.relay_url_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${tagPrefix}custom_relay_url_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    val cleaned = relayDraft.trim()
                                    if (cleaned.isEmpty()) {
                                        onSaveCustomRelayUrl("")
                                        onFeedback(relayClearedMsg, false)
                                    } else if (GeminiRelayRouter.isValidRelayUrl(cleaned)) {
                                        onSaveCustomRelayUrl(cleaned)
                                        onFeedback(relaySavedMsg, true)
                                    } else {
                                        onFeedback(relayInvalidMsg, false)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("${tagPrefix}custom_relay_save_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.relay_save_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    relayDraft = ""
                                    onSaveCustomRelayUrl("")
                                    onFeedback(relayClearedMsg, false)
                                },
                                border = BorderStroke(1.dp, PurpleBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("${tagPrefix}custom_relay_clear_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.relay_clear_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.relay_auto_failover_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = apiKeyState.autoRelayOnGeoBlock,
                                onCheckedChange = onToggleAutoRelayOnGeoBlock,
                                modifier = Modifier.testTag("${tagPrefix}auto_relay_geo_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.relay_prefer_first_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = apiKeyState.preferRelayFirst,
                                onCheckedChange = onTogglePreferRelayFirst,
                                modifier = Modifier.testTag("${tagPrefix}prefer_relay_first_switch"),
                            )
                        }

                        HorizontalDivider(color = PurpleBorder)

                        Text(
                            text = stringResource(R.string.local_llm_url_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        OutlinedTextField(
                            value = localLlmDraft,
                            onValueChange = { localLlmDraft = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.local_llm_url_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate400,
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldSuccessDark,
                                unfocusedBorderColor = PurpleBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${tagPrefix}local_llm_url_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    val cleaned = localLlmDraft.trim()
                                    if (cleaned.isEmpty()) {
                                        onSaveLocalLlmEndpointUrl("")
                                        onFeedback(localLlmClearedMsg, false)
                                    } else if (GeminiRelayRouter.normalizeLocalLlmEndpoint(cleaned).isNotEmpty()) {
                                        onSaveLocalLlmEndpointUrl(cleaned)
                                        onFeedback(localLlmSavedMsg, true)
                                    } else {
                                        onFeedback(relayInvalidMsg, false)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldSuccessDark,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("${tagPrefix}local_llm_save_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.local_llm_save_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    localLlmDraft = ""
                                    onSaveLocalLlmEndpointUrl("")
                                    onFeedback(localLlmClearedMsg, false)
                                },
                                border = BorderStroke(1.dp, PurpleBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("${tagPrefix}local_llm_clear_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.relay_clear_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }
                        }
                    }
                }
            }

            // Quick 7-Slot Status Selector Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slots.forEach { slot ->
                    val (bgColor, borderColor, textColor) = when (slot.status) {
                        GeminiKeySlotStatus.ACTIVE -> Triple(GoldTintDark, Gold400, Gold300)
                        GeminiKeySlotStatus.READY -> Triple(EmeraldTintDark, EmeraldSuccessDark.copy(alpha = 0.6f), EmeraldSuccessDark)
                        GeminiKeySlotStatus.LIMIT_REACHED -> Triple(
                            MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.error,
                        )
                        GeminiKeySlotStatus.EMPTY -> Triple(PurpleCardSurface, PurpleBorder, Slate400)
                    }
                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = GeminiApiKeyValidator.isValid(slot.key)) {
                                onSelectActiveSlot(slot.slotIndex)
                            }
                            .testTag("${tagPrefix}gemini_slot_pill_${slot.slotIndex + 1}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "#${slot.slotIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                            )
                            Text(
                                text = when (slot.status) {
                                    GeminiKeySlotStatus.ACTIVE -> "ACT"
                                    GeminiKeySlotStatus.READY -> "RDY"
                                    GeminiKeySlotStatus.LIMIT_REACHED -> "LMT"
                                    GeminiKeySlotStatus.EMPTY -> "—"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            if (hasLimited) {
                OutlinedButton(
                    onClick = {
                        onResetLimits()
                        onFeedback(limitsResetMsg, true)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}gemini_reset_limits_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.gemini_pool_reset_limits_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }

            HorizontalDivider(color = PurpleBorder)

            // All 7 Gemini API Key Input Boxes (Key #1 .. Key #7)
            slots.forEach { slot ->
                val slotNum = slot.slotIndex + 1
                var draft by remember(slot.slotIndex) { mutableStateOf(slot.key) }
                var reveal by remember(slot.slotIndex) { mutableStateOf(false) }

                LaunchedEffect(slot.key) {
                    if (slot.key.isNotEmpty() || draft.isEmpty()) {
                        draft = slot.key
                    }
                }

                val slotLabel = if (slot.slotIndex == 0) {
                    stringResource(R.string.gemini_slot_primary_label)
                } else {
                    stringResource(R.string.gemini_slot_backup_label, slotNum)
                }
                val savedMsg = if (slot.slotIndex == 0) {
                    stringResource(R.string.ai_key_saved_inline_gemini)
                } else {
                    stringResource(R.string.ai_key_saved_inline_gemini_slot, slotNum)
                }
                val hintText = if (slot.slotIndex == 0) {
                    stringResource(R.string.ai_provider_gemini_hint)
                } else {
                    stringResource(R.string.ai_provider_gemini_slot_hint, slotNum)
                }

                val inputTag = if (slot.slotIndex == 0) "${tagPrefix}local_api_key_input" else "${tagPrefix}local_gemini_api_key_input_$slotNum"
                val pasteTag = if (slot.slotIndex == 0) "${tagPrefix}local_api_key_paste_button" else "${tagPrefix}local_gemini_key_paste_button_$slotNum"
                val saveTag = if (slot.slotIndex == 0) "${tagPrefix}local_api_key_save_button" else "${tagPrefix}local_gemini_key_save_button_$slotNum"
                val clearTag = if (slot.slotIndex == 0) "${tagPrefix}local_api_key_clear_button" else "${tagPrefix}local_gemini_key_clear_button_$slotNum"

                GeminiKeySlotCard(
                    slot = slot,
                    slotLabel = slotLabel,
                    placeholder = hintText,
                    draft = draft,
                    revealKey = reveal,
                    tagPrefix = tagPrefix,
                    inputTestTag = inputTag,
                    pasteTestTag = pasteTag,
                    saveTestTag = saveTag,
                    clearTestTag = clearTag,
                    onDraftChange = { draft = it },
                    onToggleReveal = { reveal = !reveal },
                    onPasteClick = {
                        val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                        if (clip.isNotEmpty()) {
                            draft = clip
                        } else {
                            onFeedback(clipboardEmptyMsg, false)
                        }
                    },
                    onSaveClick = {
                        val trimmed = draft.trim()
                        if (!GeminiApiKeyValidator.isValid(trimmed)) {
                            onFeedback(invalidFormatMsg, false)
                        } else {
                            onSaveSlot(slot.slotIndex, trimmed)
                            onFeedback(savedMsg, true)
                        }
                    },
                    onClearClick = {
                        draft = ""
                        onClearSlot(slot.slotIndex)
                        onFeedback(keyClearedMsg, false)
                    },
                )
            }
        }
    }
}

@Composable
private fun GeminiKeySlotCard(
    slot: GeminiKeySlot,
    slotLabel: String,
    placeholder: String,
    draft: String,
    revealKey: Boolean,
    tagPrefix: String,
    inputTestTag: String,
    pasteTestTag: String,
    saveTestTag: String,
    clearTestTag: String,
    onDraftChange: (String) -> Unit,
    onToggleReveal: () -> Unit,
    onPasteClick: () -> Unit,
    onSaveClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    val (statusLabel, statusColor, cardBorderColor) = when (slot.status) {
        GeminiKeySlotStatus.ACTIVE -> Triple(
            stringResource(R.string.assembly_status_active),
            Gold300,
            Gold400.copy(alpha = 0.75f),
        )
        GeminiKeySlotStatus.READY -> Triple(
            stringResource(R.string.assembly_status_ready),
            EmeraldSuccessDark,
            EmeraldSuccessDark.copy(alpha = 0.45f),
        )
        GeminiKeySlotStatus.LIMIT_REACHED -> Triple(
            stringResource(R.string.assembly_status_limit),
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
        )
        GeminiKeySlotStatus.EMPTY -> Triple(
            stringResource(R.string.assembly_status_empty),
            Slate400,
            PurpleBorder,
        )
    }

    val draftTrimmed = draft.trim()
    val hasDraftFormatError = draftTrimmed.isNotEmpty() && !GeminiApiKeyValidator.isValid(draftTrimmed)

    Surface(
        color = PurpleCardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (slot.status == GeminiKeySlotStatus.ACTIVE) 1.2.dp else 1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}gemini_slot_card_${slot.slotIndex + 1}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (slot.key.isNotBlank()) "$statusLabel (${slot.maskedPreview})" else statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                singleLine = true,
                isError = hasDraftFormatError,
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPasteClick,
                            modifier = Modifier.testTag(pasteTestTag),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.ai_key_paste_cd),
                                tint = PurpleAccent300,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealKey) "Hide $slotLabel" else "Show $slotLabel",
                                tint = Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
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
                    .testTag(inputTestTag),
            )

            if (hasDraftFormatError) {
                Text(
                    text = stringResource(R.string.err_gemini_key_invalid_format),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonErrorDark,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSaveClick,
                    enabled = draft.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(saveTestTag),
                ) {
                    Text(
                        text = stringResource(R.string.local_api_key_save),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (slot.key.isNotBlank()) {
                    OutlinedButton(
                        onClick = onClearClick,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag(clearTestTag),
                    ) {
                        Text(
                            text = stringResource(R.string.local_api_key_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssemblyMultiKeyPoolSection(
    apiKeyState: ApiKeyConfigState,
    onSaveSlot: (Int, String) -> Unit,
    onClearSlot: (Int) -> Unit,
    onSelectActiveSlot: (Int) -> Unit,
    onResetLimits: () -> Unit,
    onFeedback: (String, Boolean) -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    val clipboardEmptyMsg = stringResource(R.string.ai_key_clipboard_empty)
    val keyClearedMsg = stringResource(R.string.ai_key_cleared_inline)
    val limitsResetMsg = stringResource(R.string.msg_assembly_limits_reset)

    val slots = apiKeyState.assemblySlots.ifEmpty {
        List(ApiKeyConfigState.TOTAL_ASSEMBLY_SLOTS) { idx ->
            AssemblyKeySlot(
                slotIndex = idx,
                key = if (idx == 0) apiKeyState.localAssemblyKey else "",
                maskedPreview = if (idx == 0) apiKeyState.assemblyMaskedPreview else "",
                status = if (idx == 0 && apiKeyState.hasLocalAssemblyKey) {
                    AssemblyKeySlotStatus.ACTIVE
                } else {
                    AssemblyKeySlotStatus.EMPTY
                },
            )
        }
    }

    val readyCount = slots.count { it.key.isNotBlank() && it.status != AssemblyKeySlotStatus.LIMIT_REACHED }
    val configuredCount = slots.count { it.key.isNotBlank() }
    val hasLimited = slots.any { it.status == AssemblyKeySlotStatus.LIMIT_REACHED }

    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (configuredCount > 0) Gold400.copy(alpha = 0.55f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assembly_multi_key_pool_section"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.assembly_pool_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Surface(
                    color = if (readyCount > 0) EmeraldTintDark else PurpleCardElevated,
                    shape = CircleShape,
                ) {
                    Text(
                        text = if (configuredCount > 0) {
                            "Key #${apiKeyState.activeAssemblySlotIndex + 1} • $readyCount/${slots.size} Ready"
                        } else {
                            "0/${slots.size} Set"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (readyCount > 0) EmeraldSuccessDark else Slate400,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("assembly_pool_summary_badge"),
                    )
                }
            }

            Text(
                text = stringResource(R.string.assembly_pool_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            Surface(
                color = if (readyCount > 0) EmeraldTintDark else PurpleCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (readyCount > 0) EmeraldSuccessDark.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assembly_recap_connected_badge"),
            ) {
                Text(
                    text = if (readyCount > 0) {
                        stringResource(R.string.assembly_recap_connected_badge)
                    } else {
                        stringResource(R.string.assembly_recap_connect_hint)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (readyCount > 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (readyCount > 0) EmeraldSuccessDark else Gold300,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }

            // Quick 6-Slot Status Selector & Limit Reset Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slots.forEach { slot ->
                    val (bgColor, borderColor, textColor) = when (slot.status) {
                        AssemblyKeySlotStatus.ACTIVE -> Triple(GoldTintDark, Gold400, Gold300)
                        AssemblyKeySlotStatus.READY -> Triple(EmeraldTintDark, EmeraldSuccessDark.copy(alpha = 0.6f), EmeraldSuccessDark)
                        AssemblyKeySlotStatus.LIMIT_REACHED -> Triple(
                            MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.error,
                        )
                        AssemblyKeySlotStatus.EMPTY -> Triple(PurpleCardSurface, PurpleBorder, Slate400)
                    }
                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = slot.key.isNotBlank()) {
                                onSelectActiveSlot(slot.slotIndex)
                            }
                            .testTag("assembly_slot_pill_${slot.slotIndex + 1}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "#${slot.slotIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                            )
                            Text(
                                text = when (slot.status) {
                                    AssemblyKeySlotStatus.ACTIVE -> "ACT"
                                    AssemblyKeySlotStatus.READY -> "RDY"
                                    AssemblyKeySlotStatus.LIMIT_REACHED -> "LMT"
                                    AssemblyKeySlotStatus.EMPTY -> "—"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            if (hasLimited) {
                OutlinedButton(
                    onClick = {
                        onResetLimits()
                        onFeedback(limitsResetMsg, true)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("assembly_reset_limits_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.assembly_pool_reset_limits_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }

            HorizontalDivider(color = PurpleBorder)

            // All 6 AssemblyAI Key Input Boxes (Key #1 Primary + 5 Backup Key Fields)
            slots.forEach { slot ->
                val slotNum = slot.slotIndex + 1
                var draft by remember(slot.slotIndex) { mutableStateOf(slot.key) }
                var reveal by remember(slot.slotIndex) { mutableStateOf(false) }

                LaunchedEffect(slot.key) {
                    if (slot.key.isNotEmpty() || draft.isEmpty()) {
                        draft = slot.key
                    }
                }

                val slotLabel = if (slot.slotIndex == 0) {
                    stringResource(R.string.assembly_slot_primary_label)
                } else {
                    stringResource(R.string.assembly_slot_backup_label, slotNum, slot.slotIndex)
                }
                val savedMsg = if (slot.slotIndex == 0) {
                    stringResource(R.string.ai_key_saved_inline_assembly)
                } else {
                    stringResource(R.string.ai_key_saved_inline_assembly_slot, slotNum)
                }
                val hintText = if (slot.slotIndex == 0) {
                    stringResource(R.string.ai_provider_assembly_hint)
                } else {
                    stringResource(R.string.ai_provider_assembly_slot_hint, slotNum)
                }

                val inputTag = if (slot.slotIndex == 0) "local_assembly_api_key_input" else "local_assembly_api_key_input_$slotNum"
                val pasteTag = if (slot.slotIndex == 0) "local_assembly_key_paste_button" else "local_assembly_key_paste_button_$slotNum"
                val saveTag = if (slot.slotIndex == 0) "local_assembly_key_save_button" else "local_assembly_key_save_button_$slotNum"
                val clearTag = if (slot.slotIndex == 0) "local_assembly_key_clear_button" else "local_assembly_key_clear_button_$slotNum"

                AssemblyKeySlotCard(
                    slot = slot,
                    slotLabel = slotLabel,
                    placeholder = hintText,
                    draft = draft,
                    revealKey = reveal,
                    inputTestTag = inputTag,
                    pasteTestTag = pasteTag,
                    saveTestTag = saveTag,
                    clearTestTag = clearTag,
                    onDraftChange = { draft = it },
                    onToggleReveal = { reveal = !reveal },
                    onPasteClick = {
                        val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                        if (clip.isNotEmpty()) {
                            draft = clip
                        } else {
                            onFeedback(clipboardEmptyMsg, false)
                        }
                    },
                    onSaveClick = {
                        onSaveSlot(slot.slotIndex, draft)
                        onFeedback(savedMsg, true)
                    },
                    onClearClick = {
                        draft = ""
                        onClearSlot(slot.slotIndex)
                        onFeedback(keyClearedMsg, false)
                    },
                )
            }
        }
    }
}

@Composable
private fun AssemblyKeySlotCard(
    slot: AssemblyKeySlot,
    slotLabel: String,
    placeholder: String,
    draft: String,
    revealKey: Boolean,
    inputTestTag: String,
    pasteTestTag: String,
    saveTestTag: String,
    clearTestTag: String,
    onDraftChange: (String) -> Unit,
    onToggleReveal: () -> Unit,
    onPasteClick: () -> Unit,
    onSaveClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    val (statusLabel, statusColor, cardBorderColor) = when (slot.status) {
        AssemblyKeySlotStatus.ACTIVE -> Triple(
            stringResource(R.string.assembly_status_active),
            Gold300,
            Gold400.copy(alpha = 0.75f),
        )
        AssemblyKeySlotStatus.READY -> Triple(
            stringResource(R.string.assembly_status_ready),
            EmeraldSuccessDark,
            EmeraldSuccessDark.copy(alpha = 0.45f),
        )
        AssemblyKeySlotStatus.LIMIT_REACHED -> Triple(
            stringResource(R.string.assembly_status_limit),
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
        )
        AssemblyKeySlotStatus.EMPTY -> Triple(
            stringResource(R.string.assembly_status_empty),
            Slate400,
            PurpleBorder,
        )
    }

    Surface(
        color = PurpleCardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (slot.status == AssemblyKeySlotStatus.ACTIVE) 1.2.dp else 1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("assembly_slot_card_${slot.slotIndex + 1}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (slot.key.isNotBlank()) "$statusLabel (${slot.maskedPreview})" else statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                singleLine = true,
                visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPasteClick,
                            modifier = Modifier.testTag(pasteTestTag),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.ai_key_paste_cd),
                                tint = PurpleAccent300,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onToggleReveal) {
                            Icon(
                                imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealKey) "Hide $slotLabel" else "Show $slotLabel",
                                tint = Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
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
                    .testTag(inputTestTag),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSaveClick,
                    enabled = draft.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag(saveTestTag),
                ) {
                    Text(
                        text = stringResource(R.string.local_api_key_save),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (slot.key.isNotBlank()) {
                    OutlinedButton(
                        onClick = onClearClick,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag(clearTestTag),
                    ) {
                        Text(
                            text = stringResource(R.string.local_api_key_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400,
                        )
                    }
                }
            }
        }
    }
}



