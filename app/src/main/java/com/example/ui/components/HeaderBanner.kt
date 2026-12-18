package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.Slate400

@Composable
fun HeaderBanner(
    selectedServer: String,
    appLanguage: AppLanguage,
    onSelectServer: (String) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var serverMenuExpanded by remember { mutableStateOf(false) }
    val servers = listOf(
        stringResource(R.string.server_1),
        stringResource(R.string.server_2),
        stringResource(R.string.server_3),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Obsidian950, PurpleDeepBgMid.copy(alpha = 0.92f))
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient purple & gold radial glow
        Canvas(modifier = Modifier.matchParentSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            val purpleRadius = (size.width * 0.50f).coerceAtLeast(1f)
            val goldRadius = (size.width * 0.45f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PurpleAccent400.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.15f),
                    radius = purpleRadius,
                ),
                center = Offset(size.width * 0.14f, size.height * 0.15f),
                radius = purpleRadius,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Gold400.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.25f),
                    radius = goldRadius,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.25f),
                radius = goldRadius,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Brand emblem & Mini Recap title
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Gold300, Gold400)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieFilter,
                            contentDescription = null,
                            tint = Obsidian950,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("header_title"),
                        )
                        Text(
                            text = stringResource(R.string.header_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Right Controls: Server Selector ("Server 1") + Language Toggle ("MM | EN")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box {
                        Surface(
                            color = PurpleCardElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { serverMenuExpanded = true }
                                .testTag("server_selector_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSuccessDark),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = selectedServer,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Slate400,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = serverMenuExpanded,
                            onDismissRequest = { serverMenuExpanded = false },
                            containerColor = PurpleCardElevated,
                        ) {
                            servers.forEach { serverName ->
                                val isSelected = serverName == selectedServer
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldSuccessDark),
                                            )
                                            Text(
                                                text = serverName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) Gold300 else PureWhite,
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Gold400,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectServer(serverName)
                                        serverMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    // Language Toggle: MM | EN
                    Surface(
                        color = PurpleCardSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                val next = if (appLanguage == AppLanguage.MM) {
                                    AppLanguage.EN
                                } else {
                                    AppLanguage.MM
                                }
                                onToggleLanguage(next)
                            }
                            .testTag("language_toggle_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "MM",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (appLanguage == AppLanguage.MM) FontWeight.Bold else FontWeight.Medium,
                                color = if (appLanguage == AppLanguage.MM) Gold300 else Slate400,
                            )
                            Text(
                                text = "|",
                                style = MaterialTheme.typography.labelMedium,
                                color = PurpleBorder,
                            )
                            Text(
                                text = "EN",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (appLanguage == AppLanguage.EN) FontWeight.Bold else FontWeight.Medium,
                                color = if (appLanguage == AppLanguage.EN) Gold300 else Slate400,
                            )
                        }
                    }
                }
            }
        }
    }
}
