package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.VideoSearchEngine
import com.example.model.VideoSearchDurationFilter
import com.example.model.VideoSearchPlatform
import com.example.model.VideoSearchPreviewInfo
import com.example.model.VideoSearchResultItem
import com.example.model.VideoSearchUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private object VideoSearchThumbCache {
    val cache = LruCache<String, Bitmap>(48)
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}

@Composable
private fun rememberRemoteSearchThumb(
    url: String?,
    platform: VideoSearchPlatform,
): Bitmap? {
    var bmp by remember(url) { mutableStateOf(url?.let { VideoSearchThumbCache.cache.get(it) }) }
    LaunchedEffect(url) {
        if (url.isNullOrBlank() || bmp != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36",
                    )
                if (platform == VideoSearchPlatform.BILIBILI) {
                    reqBuilder.header("Referer", "https://www.bilibili.com/")
                }
                VideoSearchThumbCache.client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val bytes = resp.body?.bytes() ?: return@use null
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                }
            }.getOrNull()
        }
        if (loaded != null && url.isNotBlank()) {
            VideoSearchThumbCache.cache.put(url, loaded)
            bmp = loaded
        }
    }
    return bmp
}

@Composable
fun VideoSearchScreen(
    state: VideoSearchUiState,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectPlatform: (VideoSearchPlatform) -> Unit,
    onSelectDurationFilter: (VideoSearchDurationFilter) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onSearchSubmit: () -> Unit,
    onPreviewItem: (VideoSearchResultItem) -> Unit,
    onDismissPreview: () -> Unit,
    onSendToRecap: (VideoSearchResultItem) -> Unit,
    onSendToSplitter: (VideoSearchResultItem) -> Unit,
    onSendToDownload: (VideoSearchResultItem) -> Unit,
    onLoadMore: () -> Unit = {},
    onCopyWatchUrl: (VideoSearchResultItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    state.activePreview?.let { preview ->
        VideoSearchPreviewDialog(
            preview = preview,
            onDismiss = onDismissPreview,
            onSendToRecap = { onSendToRecap(preview.item) },
            onSendToSplitter = { onSendToSplitter(preview.item) },
            onSendToDownload = { onSendToDownload(preview.item) },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .testTag("video_search_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Surface(
            color = Obsidian900.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("video_search_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.video_search_screen_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.video_search_screen_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search input row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.video_search_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 1,
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Gold400,
                        )
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = Slate400,
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedContainerColor = Obsidian950,
                        unfocusedContainerColor = Obsidian950,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_search_input"),
                )

                Button(
                    onClick = onSearchSubmit,
                    enabled = state.query.isNotBlank() && !state.isSearching,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("video_search_submit_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.video_search_go_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Platform Filter Row (All / YouTube / Bilibili)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VideoSearchPlatform.entries.forEach { platform ->
                    val selected = state.selectedPlatform == platform
                    Surface(
                        color = if (selected) PurpleTintDark else Obsidian950,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPlatform(platform) }
                            .testTag("video_search_platform_${platform.name}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = platform.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Gold300 else Slate200,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Duration Filter Row (All / <5m / 10m+ Long)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VideoSearchDurationFilter.entries.forEach { durFilter ->
                    val selected = state.selectedDurationFilter == durFilter
                    Surface(
                        color = if (selected) GoldTintDark else Obsidian950,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectDurationFilter(durFilter) }
                            .testTag("video_search_duration_${durFilter.name}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = durFilter.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Gold300 else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Recent Searches when query is empty & history exists
            if (state.recentQueries.isNotEmpty() && state.query.isBlank() && !state.isSearching) {
                Surface(
                    color = PurpleCardSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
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
                                text = stringResource(R.string.video_search_recent_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                            Text(
                                text = stringResource(R.string.video_search_clear_history),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate400,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onClearHistory)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                        state.recentQueries.chunked(2).forEach { rowTags ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowTags.forEach { tag ->
                                    OutlinedButton(
                                        onClick = {
                                            onQueryChange(tag)
                                            onSearchSubmit()
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, PurpleBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize(),
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (rowTags.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Quick Topic Suggestions when idle
            if (!state.hasSearchedOnce && state.results.isEmpty() && !state.isSearching) {
                Surface(
                    color = PurpleCardSurface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.video_search_quick_chips_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        val suggestions = listOf(
                            "Manhwa Recap",
                            "漫剧 逆袭",
                            "Action Movie Trailer",
                            "Anime Recap",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            suggestions.take(2).forEach { tag ->
                                OutlinedButton(
                                    onClick = {
                                        onQueryChange(tag)
                                        onSearchSubmit()
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            suggestions.drop(2).forEach { tag ->
                                OutlinedButton(
                                    onClick = {
                                        onQueryChange(tag)
                                        onSearchSubmit()
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.isSearching) {
                Surface(
                    color = PurpleCardElevated,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = stringResource(R.string.video_search_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                        )
                    }
                }
            } else if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonTintDark,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonErrorDark,
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                        )
                    }
                }
            }

            val filteredResults = remember(state.results, state.selectedDurationFilter) {
                state.results.filter { VideoSearchEngine.matchesDurationFilter(it, state.selectedDurationFilter) }
            }

            val clipboardManager = LocalClipboardManager.current

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(
                    items = filteredResults,
                    key = { it.id },
                ) { item ->
                    VideoSearchResultCard(
                        item = item,
                        onPreview = { onPreviewItem(item) },
                        onRecap = { onSendToRecap(item) },
                        onSplit = { onSendToSplitter(item) },
                        onDownload = { onSendToDownload(item) },
                        onCopyLink = {
                            clipboardManager.setText(AnnotatedString(item.watchUrl))
                            onCopyWatchUrl(item)
                        },
                    )
                }

                if (state.canLoadMore && filteredResults.isNotEmpty() && !state.isSearching) {
                    item(key = "load_more_btn") {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !state.isLoadingMore,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("video_search_load_more_btn"),
                        ) {
                            if (state.isLoadingMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Gold400,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(R.string.video_search_load_more_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                    }
                }

                if (state.hasSearchedOnce && filteredResults.isEmpty() && !state.isSearching && state.errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = PurpleCardSurface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.video_search_empty_results),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSearchResultCard(
    item: VideoSearchResultItem,
    onPreview: () -> Unit,
    onRecap: () -> Unit,
    onSplit: () -> Unit,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit = {},
) {
    val thumbBmp = rememberRemoteSearchThumb(item.thumbnailUrl, item.platform)
    val platformBadgeColor = if (item.platform == VideoSearchPlatform.YOUTUBE) {
        CrimsonErrorDark
    } else {
        PurpleAccent300
    }

    Surface(
        color = PurpleCardSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_search_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Obsidian950)
                        .border(1.dp, PurpleBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreview),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbBmp != null) {
                        Image(
                            bitmap = thumbBmp.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Surface(
                        color = Obsidian950.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                    ) {
                        Text(
                            text = item.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, platformBadgeColor.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = item.platform.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = platformBadgeColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        if (item.viewCountLabel.isNotBlank()) {
                            Text(
                                text = item.viewCountLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = item.channelName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onCopyLink,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("video_search_copy_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.video_search_link_copied),
                        tint = Slate200,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Action Buttons (Preview / Recap / Split / Download)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onPreview,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = onRecap,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Recap",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onSplit,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Split",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onDownload,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoSearchPreviewDialog(
    preview: VideoSearchPreviewInfo,
    onDismiss: () -> Unit,
    onSendToRecap: () -> Unit,
    onSendToSplitter: () -> Unit,
    onSendToDownload: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Obsidian900,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp),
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
                    Text(
                        text = preview.item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Preview",
                            tint = Slate400,
                        )
                    }
                }

                when {
                    preview.isLoading -> {
                        Row(
                            modifier = Modifier.padding(vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.video_search_preview_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                        }
                    }
                    !preview.playableStreamUrl.isNullOrBlank() -> {
                        val thumbBmp = rememberRemoteSearchThumb(preview.item.thumbnailUrl, preview.item.platform)
                        SplitterInlineSourcePlayer(
                            sourceUri = Uri.parse(preview.playableStreamUrl),
                            sourceHeaders = preview.playableHeaders,
                            fallbackThumbnail = thumbBmp,
                            totalDurationMs = preview.durationMs ?: 120_000L,
                            pauseSignal = false,
                        )
                    }
                    else -> {
                        Surface(
                            color = Obsidian950,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = preview.errorMessage ?: stringResource(R.string.video_search_external_preview_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate200,
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(preview.item.watchUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.dp, Gold400),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open on ${preview.item.platform.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                    )
                                }
                            }
                        }
                    }
                }

                if (!preview.captionPreview.isNullOrBlank()) {
                    Surface(
                        color = EmeraldTintDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Captions Ready: ${preview.captionPreview.take(180)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccessDark,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSendToRecap,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("Recap", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSendToSplitter,
                        border = BorderStroke(1.dp, PurpleAccent400),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("Split", color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSendToDownload,
                        border = BorderStroke(1.dp, EmeraldSuccessDark),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("Download", color = EmeraldSuccessDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
