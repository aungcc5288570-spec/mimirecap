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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.R
import com.example.data.AiProvider
import com.example.data.ApiKeyConfigState
import com.example.data.ApiKeySource
import com.example.data.GeminiModelOption
import com.example.data.GroqLlmModel
import com.example.data.GroqWhisperModel
import com.example.data.WatchlistNoteEntity
import com.example.model.AppLanguage
import com.example.model.AutoDisclaimerConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.ProjectDraft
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
                "ဗီဒီယို၊ အသံနှင့် စာတန်းထိုး Tool ၇ မျိုးလုံးကို တစ်နေရာတည်းမှ အသုံးပြုနိုင်ပါသည်"
            } else {
                "Access all 7 video, audio, dubbing, and subtitle generation tools"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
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
    }
}

@Composable
fun WalletTab(
    selectedServer: String,
    watchlistCount: Int,
    appLanguage: AppLanguage,
    onSwitchToTools: () -> Unit,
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
                    text = if (appLanguage == AppLanguage.MM) "Unlimited Studio Mode" else "Unlimited Studio Mode",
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
    onSelectAiProvider: (AiProvider) -> Unit = {},
    onSelectGeminiModel: (GeminiModelOption) -> Unit = {},
    onSelectGroqWhisperModel: (GroqWhisperModel) -> Unit = {},
    onSelectGroqLlmModel: (GroqLlmModel) -> Unit = {},
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onSaveGroqKey: (String) -> Unit = {},
    onClearGroqKey: () -> Unit = {},
    onSaveAssemblyKey: (String) -> Unit = {},
    onClearAssemblyKey: () -> Unit = {},
    onToggleDisclaimer: (Boolean) -> Unit = {},
    onUpdateDisclaimerText: (String) -> Unit = {},
    onResetDisclaimer: () -> Unit = {},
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

        // Multi-Provider AI & Local-First Key Storage Card (Gemini + Groq + Assembly)
        MultiProviderApiKeyCard(
            apiKeyState = apiKeyState,
            onSelectProvider = onSelectAiProvider,
            onSelectGeminiModel = onSelectGeminiModel,
            onSelectGroqWhisperModel = onSelectGroqWhisperModel,
            onSelectGroqLlmModel = onSelectGroqLlmModel,
            onSaveGeminiKey = onSaveApiKey,
            onClearGeminiKey = onClearApiKey,
            onSaveGroqKey = onSaveGroqKey,
            onClearGroqKey = onClearGroqKey,
            onSaveAssemblyKey = onSaveAssemblyKey,
            onClearAssemblyKey = onClearAssemblyKey,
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
                    imageVector = Icons.Rounded.Lock,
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
    onSelectProvider: (AiProvider) -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onSelectGroqWhisperModel: (GroqWhisperModel) -> Unit,
    onSelectGroqLlmModel: (GroqLlmModel) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onClearGeminiKey: () -> Unit,
    onSaveGroqKey: (String) -> Unit,
    onClearGroqKey: () -> Unit,
    onSaveAssemblyKey: (String) -> Unit,
    onClearAssemblyKey: () -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    var geminiDraft by remember { mutableStateOf("") }
    var revealGemini by remember { mutableStateOf(false) }
    var groqDraft by remember { mutableStateOf("") }
    var revealGroq by remember { mutableStateOf(false) }
    var assemblyDraft by remember { mutableStateOf(apiKeyState.localAssemblyKey) }
    var revealAssembly by remember { mutableStateOf(false) }
    var inlineFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(apiKeyState.localAssemblyKey) {
        if (apiKeyState.localAssemblyKey.isNotEmpty() || assemblyDraft.isEmpty()) {
            assemblyDraft = apiKeyState.localAssemblyKey
        }
    }

    val geminiSavedMsg = stringResource(R.string.ai_key_saved_inline_gemini)
    val groqSavedMsg = stringResource(R.string.ai_key_saved_inline_groq)
    val assemblySavedMsg = stringResource(R.string.ai_key_saved_inline_assembly)
    val keyClearedMsg = stringResource(R.string.ai_key_cleared_inline)
    val clipboardEmptyMsg = stringResource(R.string.ai_key_clipboard_empty)

    val activeSource = if (apiKeyState.selectedProvider == AiProvider.GROQ) {
        apiKeyState.groqSource
    } else {
        apiKeyState.geminiSource
    }
    val activeMask = if (apiKeyState.selectedProvider == AiProvider.GROQ) {
        apiKeyState.groqMaskedPreview
    } else {
        apiKeyState.geminiMaskedPreview
    }
    val statusText = when (activeSource) {
        ApiKeySource.LOCAL_USER -> "${apiKeyState.selectedProvider.name} Local ($activeMask)"
        ApiKeySource.BUILD_CONFIG -> "${apiKeyState.selectedProvider.name} Env ($activeMask)"
        ApiKeySource.NONE -> "Demo Mode (No Key)"
    }
    val statusColor = when (activeSource) {
        ApiKeySource.LOCAL_USER -> EmeraldSuccessDark
        ApiKeySource.BUILD_CONFIG -> Gold300
        ApiKeySource.NONE -> Slate400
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

            // Active Provider Toggle Row (Gemini vs Groq)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiProvider.entries.forEach { provider ->
                    val selected = apiKeyState.selectedProvider == provider
                    val keyReady = if (provider == AiProvider.GEMINI) {
                        apiKeyState.geminiSource != ApiKeySource.NONE
                    } else {
                        apiKeyState.groqSource != ApiKeySource.NONE
                    }
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectProvider(provider) }
                            .testTag("ai_provider_chip_${provider.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (provider == AiProvider.GEMINI) {
                                    stringResource(R.string.ai_provider_gemini_label)
                                } else {
                                    stringResource(R.string.ai_provider_groq_label)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Gold300 else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (keyReady) "Key Configured" else "Key Not Set",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (keyReady) EmeraldSuccessDark else Slate400,
                            )
                        }
                    }
                }
            }

            // Active Provider Model Configuration
            if (apiKeyState.selectedProvider == AiProvider.GEMINI) {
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
            } else {
                Text(
                    text = stringResource(R.string.ai_groq_whisper_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GroqWhisperModel.entries.forEach { wModel ->
                        val active = apiKeyState.groqWhisperModel == wModel
                        Surface(
                            color = if (active) GoldTintDark else Obsidian950,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectGroqWhisperModel(wModel) }
                                .testTag("groq_whisper_${wModel.name}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = wModel.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Gold300 else PureWhite,
                                )
                                Text(
                                    text = wModel.speedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Gold400 else Slate400,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.ai_groq_llm_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GroqLlmModel.entries.forEach { llm ->
                        val active = apiKeyState.groqLlmModel == llm
                        Surface(
                            color = if (active) PurpleTintDark else Obsidian950,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectGroqLlmModel(llm) }
                                .testTag("groq_llm_${llm.name}"),
                        ) {
                            Text(
                                text = llm.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) PureWhite else Slate400,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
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

            // Dedicated local-first input card for GEMINI_API_KEY
            ProviderKeyEntryBox(
                keyName = "GEMINI_API_KEY",
                isActiveProvider = apiKeyState.selectedProvider == AiProvider.GEMINI,
                isConfigured = apiKeyState.geminiSource != ApiKeySource.NONE,
                hasLocalKey = apiKeyState.hasLocalGeminiKey,
                maskedPreview = apiKeyState.geminiMaskedPreview,
                draft = geminiDraft,
                revealKey = revealGemini,
                placeholder = stringResource(R.string.ai_provider_gemini_hint),
                inputTestTag = "local_api_key_input",
                pasteTestTag = "local_api_key_paste_button",
                saveTestTag = "local_api_key_save_button",
                clearTestTag = "local_api_key_clear_button",
                onDraftChange = { geminiDraft = it },
                onToggleReveal = { revealGemini = !revealGemini },
                onPasteClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                        geminiDraft = clip
                    } else {
                        inlineFeedback = clipboardEmptyMsg to false
                    }
                },
                onSaveClick = {
                    onSaveGeminiKey(geminiDraft)
                    geminiDraft = ""
                    inlineFeedback = geminiSavedMsg to true
                },
                onClearClick = {
                    onClearGeminiKey()
                    inlineFeedback = keyClearedMsg to false
                },
            )

            // Dedicated local-first input card for GROQ_API_KEY
            ProviderKeyEntryBox(
                keyName = "GROQ_API_KEY",
                isActiveProvider = apiKeyState.selectedProvider == AiProvider.GROQ,
                isConfigured = apiKeyState.groqSource != ApiKeySource.NONE,
                hasLocalKey = apiKeyState.hasLocalGroqKey,
                maskedPreview = apiKeyState.groqMaskedPreview,
                draft = groqDraft,
                revealKey = revealGroq,
                placeholder = stringResource(R.string.ai_provider_groq_hint),
                inputTestTag = "local_groq_api_key_input",
                pasteTestTag = "local_groq_key_paste_button",
                saveTestTag = "local_groq_key_save_button",
                clearTestTag = "local_groq_key_clear_button",
                onDraftChange = { groqDraft = it },
                onToggleReveal = { revealGroq = !revealGroq },
                onPasteClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                        groqDraft = clip
                    } else {
                        inlineFeedback = clipboardEmptyMsg to false
                    }
                },
                onSaveClick = {
                    onSaveGroqKey(groqDraft)
                    groqDraft = ""
                    inlineFeedback = groqSavedMsg to true
                },
                onClearClick = {
                    onClearGroqKey()
                    inlineFeedback = keyClearedMsg to false
                },
            )

            // Dedicated local-first input card for ASSEMBLY_API_KEY (view, enter, save)
            ProviderKeyEntryBox(
                keyName = "Assembly Key (ASSEMBLY_API_KEY)",
                isActiveProvider = false,
                isConfigured = apiKeyState.assemblySource != ApiKeySource.NONE,
                hasLocalKey = apiKeyState.hasLocalAssemblyKey,
                maskedPreview = apiKeyState.assemblyMaskedPreview,
                draft = assemblyDraft,
                revealKey = revealAssembly,
                placeholder = stringResource(R.string.ai_provider_assembly_hint),
                inputTestTag = "local_assembly_api_key_input",
                pasteTestTag = "local_assembly_key_paste_button",
                saveTestTag = "local_assembly_key_save_button",
                clearTestTag = "local_assembly_key_clear_button",
                onDraftChange = { assemblyDraft = it },
                onToggleReveal = { revealAssembly = !revealAssembly },
                onPasteClick = {
                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                    if (clip.isNotEmpty()) {
                        assemblyDraft = clip
                    } else {
                        inlineFeedback = clipboardEmptyMsg to false
                    }
                },
                onSaveClick = {
                    onSaveAssemblyKey(assemblyDraft)
                    inlineFeedback = assemblySavedMsg to true
                },
                onClearClick = {
                    assemblyDraft = ""
                    onClearAssemblyKey()
                    inlineFeedback = keyClearedMsg to false
                },
            )
        }
    }
}

@Composable
private fun ProviderKeyEntryBox(
    keyName: String,
    isActiveProvider: Boolean,
    isConfigured: Boolean,
    hasLocalKey: Boolean,
    maskedPreview: String,
    draft: String,
    revealKey: Boolean,
    placeholder: String,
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
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isActiveProvider) 1.2.dp else 1.dp,
            color = if (isActiveProvider) Gold400.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = keyName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    if (isActiveProvider) {
                        Surface(
                            color = GoldTintDark,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = if (isConfigured) "Saved ($maskedPreview)" else "Not Set",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isConfigured) EmeraldSuccessDark else Slate400,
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
                                contentDescription = if (revealKey) "Hide $keyName" else "Show $keyName",
                                tint = Gold400,
                                modifier = Modifier.size(19.dp),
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

                if (hasLocalKey) {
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


