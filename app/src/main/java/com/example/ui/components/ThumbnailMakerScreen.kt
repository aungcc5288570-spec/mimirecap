package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SharedPreferencesWatermarkStore
import com.example.data.ThumbnailCoverEngine
import com.example.model.BurmeseSubtitleFont
import com.example.model.DeviceSaveState
import com.example.model.ThumbnailAspectRatio
import com.example.model.ThumbnailBackgroundSource
import com.example.model.ThumbnailMakerState
import com.example.model.ThumbnailTemplateStyle
import com.example.ui.theme.EmeraldSuccessDark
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
import kotlin.math.roundToInt

private val HEADLINE_COLOR_SWATCHES = listOf(
    0xFFF5C451L, // Burnished Gold
    0xFFFFFFFFL, // Pure White
    0xFF38BDF8L, // Sky Cyan
    0xFFFF6B6BL, // Coral Red
    0xFF34D399L, // Emerald
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThumbnailMakerScreen(
    state: ThumbnailMakerState,
    onClose: () -> Unit,
    onUpdateState: ((ThumbnailMakerState) -> ThumbnailMakerState) -> Unit,
    onScrubFrameTimestamp: (Long) -> Unit,
    onSelectBackgroundSource: (ThumbnailBackgroundSource) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onGenerateAiSuggestions: () -> Unit,
    onSaveToGallery: () -> Unit,
    onSaveToFiles: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val fontFamily = remember(state.font) { FontFamily(Font(state.font.fontResId)) }

    var customImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(state.customImageUriString, state.backgroundSource) {
        val uriStr = state.customImageUriString
        if (state.backgroundSource == ThumbnailBackgroundSource.CUSTOM_IMAGE && !uriStr.isNullOrBlank()) {
            customImageBitmap = withContext(Dispatchers.IO) {
                SharedPreferencesWatermarkStore.decodeSampledBitmap(
                    context = context,
                    uri = Uri.parse(uriStr),
                    maxDimPx = 960,
                )
            }
        } else if (uriStr.isNullOrBlank()) {
            customImageBitmap = null
        }
    }

    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(state.logoUriString, state.showChannelLogo) {
        val uriStr = state.logoUriString
        logoBitmap = if (state.showChannelLogo && !uriStr.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                SharedPreferencesWatermarkStore.decodeSampledBitmap(
                    context = context,
                    uri = Uri.parse(uriStr),
                    maxDimPx = 128,
                )
            }
        } else {
            null
        }
    }

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("thumbnail_maker_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("thumbnail_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Gold300,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.thumbnail_maker_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.thumbnail_maker_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Live Cover Canvas Preview (Fixed at top for instant WYSIWYG updates)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 170.dp, max = 240.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                ThumbnailLiveCanvasPreview(
                    state = state,
                    customImageBitmap = customImageBitmap,
                    logoBitmap = logoBitmap,
                    fontFamily = fontFamily,
                )
            }

            // Scrollable Studio Controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Background Source + Video Frame Scrubber
                StudioControlCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val hasVideo = state.sourceVideoUri != null
                        SourceChoiceButton(
                            selected = state.backgroundSource == ThumbnailBackgroundSource.VIDEO_FRAME,
                            enabled = hasVideo,
                            icon = Icons.Rounded.MovieFilter,
                            label = stringResource(R.string.thumbnail_bg_video_btn),
                            onClick = { onSelectBackgroundSource(ThumbnailBackgroundSource.VIDEO_FRAME) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("thumbnail_bg_video_button"),
                        )
                        SourceChoiceButton(
                            selected = state.backgroundSource == ThumbnailBackgroundSource.CUSTOM_IMAGE,
                            enabled = true,
                            icon = Icons.Rounded.Image,
                            label = stringResource(R.string.thumbnail_bg_photo_btn),
                            onClick = onPickCustomPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("thumbnail_bg_photo_button"),
                        )
                        SourceChoiceButton(
                            selected = state.backgroundSource == ThumbnailBackgroundSource.STUDIO_GRADIENT,
                            enabled = true,
                            icon = Icons.Rounded.Brush,
                            label = stringResource(R.string.thumbnail_bg_gradient_btn),
                            onClick = { onSelectBackgroundSource(ThumbnailBackgroundSource.STUDIO_GRADIENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("thumbnail_bg_gradient_button"),
                        )
                    }

                    if (state.backgroundSource == ThumbnailBackgroundSource.VIDEO_FRAME &&
                        state.sourceVideoUri != null
                    ) {
                        val safeDuration = state.videoDurationMs.coerceAtLeast(1_000L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.thumbnail_frame_time_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate200,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${ThumbnailCoverEngine.formatTimestampChip(state.frameTimestampMs)} / ${
                                    ThumbnailCoverEngine.formatTimestampChip(safeDuration)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = Gold300,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Slider(
                            value = state.frameTimestampMs.coerceIn(0L, safeDuration).toFloat(),
                            onValueChange = { onScrubFrameTimestamp(it.roundToInt().toLong()) },
                            valueRange = 0f..safeDuration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = Gold400,
                                inactiveTrackColor = Obsidian950,
                            ),
                            modifier = Modifier.testTag("thumbnail_frame_slider"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "0%" to 0f,
                                "25%" to 0.25f,
                                "50%" to 0.50f,
                                "75%" to 0.75f,
                            ).forEach { (label, frac) ->
                                val jumpMs = (safeDuration * frac).roundToInt().toLong()
                                FilterChip(
                                    selected = kotlin.math.abs(state.frameTimestampMs - jumpMs) < 900L,
                                    onClick = { onScrubFrameTimestamp(jumpMs) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PurpleTintDark,
                                        selectedLabelColor = Gold300,
                                        containerColor = Obsidian900,
                                        labelColor = Slate400,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }
                }

                // 2. AI Headline Suggestions & Cover Copy
                StudioControlCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.thumbnail_headline_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        OutlinedButton(
                            onClick = onGenerateAiSuggestions,
                            enabled = !state.isGeneratingSuggestions,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("thumbnail_ai_suggest_button"),
                        ) {
                            if (state.isGeneratingSuggestions) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Gold400,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.thumbnail_ai_generating),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold300,
                                    maxLines = 1,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.thumbnail_ai_suggest_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }
                    }

                    if (state.aiSuggestions.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.aiSuggestions.forEachIndexed { idx, suggestion ->
                                val selected = state.headlineText.trim() == suggestion.trim()
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateState { it.copy(headlineText = suggestion) }
                                    },
                                    label = {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldTintDark,
                                        selectedLabelColor = Gold300,
                                        containerColor = Obsidian900,
                                        labelColor = Slate200,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = PurpleBorder,
                                        selectedBorderColor = Gold400,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("thumbnail_suggestion_chip_$idx"),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.headlineText,
                        onValueChange = { raw ->
                            onUpdateState { it.copy(headlineText = raw.take(80)) }
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.thumbnail_headline_hint),
                                color = Slate400,
                            )
                        },
                        maxLines = 2,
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
                            .testTag("thumbnail_headline_input"),
                    )

                    Text(
                        text = stringResource(R.string.thumbnail_badge_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate200,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThumbnailCoverEngine.BADGE_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = state.badgeText == preset,
                                onClick = { onUpdateState { it.copy(badgeText = preset) } },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleTintDark,
                                    selectedLabelColor = Gold300,
                                    containerColor = Obsidian900,
                                    labelColor = Slate400,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.badgeText,
                            onValueChange = { raw -> onUpdateState { it.copy(badgeText = raw.take(28)) } },
                            label = { Text(stringResource(R.string.thumbnail_badge_label)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                focusedLabelColor = Gold300,
                                unfocusedLabelColor = Slate400,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = state.channelTag,
                            onValueChange = { raw -> onUpdateState { it.copy(channelTag = raw.take(28)) } },
                            label = { Text(stringResource(R.string.thumbnail_channel_label)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Gold400,
                                unfocusedBorderColor = PurpleBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite,
                                focusedLabelColor = Gold300,
                                unfocusedLabelColor = Slate400,
                                focusedContainerColor = Obsidian950,
                                unfocusedContainerColor = Obsidian950,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (!state.logoUriString.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.thumbnail_include_logo_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate200,
                            )
                            Switch(
                                checked = state.showChannelLogo,
                                onCheckedChange = { checked ->
                                    onUpdateState { it.copy(showChannelLogo = checked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Obsidian950,
                                    checkedTrackColor = Gold400,
                                ),
                            )
                        }
                    }
                }

                // 3. Aspect Ratio, Template, Font & Visual Polish
                StudioControlCard {
                    Text(
                        text = stringResource(R.string.thumbnail_aspect_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThumbnailAspectRatio.entries.forEach { ratio ->
                            val selected = ratio == state.aspectRatio
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateState { it.copy(aspectRatio = ratio) } },
                                label = {
                                    Text(
                                        text = "${ratio.label} (${ratio.description})",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleTintDark,
                                    selectedLabelColor = Gold300,
                                    containerColor = Obsidian900,
                                    labelColor = Slate400,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("thumbnail_aspect_${ratio.name}"),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.thumbnail_template_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThumbnailTemplateStyle.entries.forEach { tpl ->
                            val selected = tpl == state.templateStyle
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateState { it.copy(templateStyle = tpl) } },
                                label = {
                                    Text(
                                        text = tpl.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldTintDark,
                                    selectedLabelColor = Gold300,
                                    containerColor = Obsidian900,
                                    labelColor = Slate400,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("thumbnail_template_${tpl.name}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BurmeseSubtitleFont.entries.forEach { fontOpt ->
                            FilterChip(
                                selected = state.font == fontOpt,
                                onClick = { onUpdateState { it.copy(font = fontOpt) } },
                                label = { Text(fontOpt.displayName, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PurpleTintDark,
                                    selectedLabelColor = Gold300,
                                    containerColor = Obsidian900,
                                    labelColor = Slate400,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.thumbnail_color_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate200,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HEADLINE_COLOR_SWATCHES.forEach { argb ->
                                val selected = state.headlineColorArgb == argb
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) PureWhite else PurpleBorder,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            onUpdateState { it.copy(headlineColorArgb = argb) }
                                        },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stringResource(R.string.thumbnail_text_scale_label)} (${(state.textScale * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Slider(
                                value = state.textScale,
                                onValueChange = { v -> onUpdateState { it.copy(textScale = v) } },
                                valueRange = 0.75f..1.45f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Gold400,
                                    activeTrackColor = Gold400,
                                    inactiveTrackColor = Obsidian950,
                                ),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stringResource(R.string.thumbnail_vignette_label)} (${(state.vignetteStrength * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Slider(
                                value = state.vignetteStrength,
                                onValueChange = { v -> onUpdateState { it.copy(vignetteStrength = v) } },
                                valueRange = 0f..0.90f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PurpleAccent300,
                                    activeTrackColor = PurpleAccent400,
                                    inactiveTrackColor = Obsidian950,
                                ),
                            )
                        }
                    }
                }

                DeviceSaveProgressBanner(saveState = state.saveState)
            }

            // Sticky Export Bottom Bar
            HorizontalDivider(color = PurpleBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Obsidian950.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isSaving = state.saveState is DeviceSaveState.Saving
                Button(
                    onClick = onSaveToGallery,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSuccessDark,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("thumbnail_save_gallery_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.thumbnail_save_gallery_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onSaveToFiles,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, Gold400),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("thumbnail_save_files_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.thumbnail_save_files_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThumbnailLiveCanvasPreview(
    state: ThumbnailMakerState,
    customImageBitmap: Bitmap?,
    logoBitmap: Bitmap?,
    fontFamily: FontFamily,
) {
    Box(
        modifier = Modifier
            .aspectRatio(state.aspectRatio.ratio)
            .clip(RoundedCornerShape(14.dp))
            .background(Obsidian950)
            .border(1.5.dp, Gold400.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .testTag("thumbnail_preview_canvas"),
    ) {
        // 1. Background layer
        val previewBitmap = when (state.backgroundSource) {
            ThumbnailBackgroundSource.VIDEO_FRAME -> state.capturedFrameBitmap
            ThumbnailBackgroundSource.CUSTOM_IMAGE -> customImageBitmap
            ThumbnailBackgroundSource.STUDIO_GRADIENT -> null
        }

        if (previewBitmap != null) {
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.thumbnail_maker_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A0F32), Color(0xFF0A0714), Color(0xFF281709))
                        )
                    ),
            )
        }

        // 2. Template Vignette Scrim
        val v = state.vignetteStrength.coerceIn(0f, 0.90f)
        when (state.templateStyle) {
            ThumbnailTemplateStyle.CINEMA_BOTTOM -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF090711).copy(alpha = v * 0.25f),
                                    Color.Transparent,
                                    Color(0xFF090711).copy(alpha = (v * 0.92f).coerceIn(0f, 0.96f)),
                                )
                            )
                        ),
                )
            }
            ThumbnailTemplateStyle.SPLIT_POSTER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.55f to Color.Transparent,
                                0.62f to Color(0xFF110B22).copy(alpha = 0.92f),
                                1.0f to Color(0xFF090711).copy(alpha = 0.96f),
                            )
                        ),
                )
            }
            ThumbnailTemplateStyle.REELS_CENTER_POP -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090711).copy(alpha = v * 0.52f)),
                )
            }
            ThumbnailTemplateStyle.MINIMAL_CORNER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF090711).copy(alpha = (v * 0.85f).coerceIn(0f, 0.9f)),
                                )
                            )
                        ),
                )
            }
        }

        if (state.isCapturingFrame && state.backgroundSource == ThumbnailBackgroundSource.VIDEO_FRAME) {
            CircularProgressIndicator(
                color = Gold400,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .size(28.dp)
                    .align(Alignment.Center),
            )
        }

        // 3. Top Badge + Resolution Chip
        val badge = state.badgeText.trim()
        if (badge.isNotEmpty()) {
            val badgeAlign = if (state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP) {
                Alignment.TopCenter
            } else {
                Alignment.TopStart
            }
            Surface(
                color = Gold400,
                shape = CircleShape,
                modifier = Modifier
                    .align(badgeAlign)
                    .padding(12.dp),
            ) {
                Text(
                    text = badge,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    color = Obsidian950,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }

        Surface(
            color = Obsidian950.copy(alpha = 0.72f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) {
            Text(
                text = "${state.aspectRatio.exportWidth}×${state.aspectRatio.exportHeight}",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = Slate200,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        // 4. Headline & Footer
        val headline = state.headlineText.trim().ifEmpty { "MINI RECAP COVER" }
        val scaledFontSize = (17f * state.textScale.coerceIn(0.75f, 1.45f)).sp
        val headlineColor = Color(state.headlineColorArgb)
        val isCentered = state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP ||
            state.templateStyle == ThumbnailTemplateStyle.SPLIT_POSTER

        val headlineAlign = when (state.templateStyle) {
            ThumbnailTemplateStyle.REELS_CENTER_POP -> Alignment.Center
            else -> Alignment.BottomStart
        }

        Box(
            modifier = Modifier
                .align(headlineAlign)
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = if (state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP) 0.dp else 30.dp,
                ),
            contentAlignment = if (isCentered) Alignment.Center else Alignment.CenterStart,
        ) {
            val textContent: @Composable () -> Unit = {
                Text(
                    text = headline,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = scaledFontSize,
                    lineHeight = (scaledFontSize.value * 1.2f).sp,
                    color = headlineColor,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(color = Color.Black, blurRadius = 8f)
                    ),
                )
            }

            if (state.templateStyle == ThumbnailTemplateStyle.REELS_CENTER_POP) {
                Surface(
                    color = Obsidian950.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.85f)),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        textContent()
                    }
                }
            } else {
                textContent()
            }
        }

        // 5. Channel Footer
        val handle = state.channelTag.trim()
        if (handle.isNotEmpty() || logoBitmap != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape),
                    )
                }
                if (handle.isNotEmpty()) {
                    Text(
                        text = handle,
                        fontFamily = fontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioControlCard(
    content: @Composable () -> Unit,
) {
    Surface(
        color = PurpleCardSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SourceChoiceButton(
    selected: Boolean,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = when {
            !enabled -> Obsidian900.copy(alpha = 0.45f)
            selected -> PurpleTintDark
            else -> PurpleCardElevated
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) Gold400 else PurpleBorder,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!enabled) Slate400 else if (selected) Gold400 else Slate200,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (!enabled) Slate400 else if (selected) Gold300 else Slate200,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
