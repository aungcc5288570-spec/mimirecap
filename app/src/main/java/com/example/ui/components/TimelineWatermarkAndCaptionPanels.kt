package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnimatedCaptionEngine
import com.example.data.SharedPreferencesWatermarkStore
import com.example.model.CaptionAnimationStyle
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveAnimatedCaptionPreview(
    cue: SrtCue?,
    fallbackText: String,
    playheadMs: Long,
    style: SubtitleStyleConfig,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    val activeStyle = style.captionAnimation
    Surface(
        color = Color(style.backgroundColorArgb),
        shape = RoundedCornerShape(style.backgroundCornerRadiusDp.dp),
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("timeline_subtitle_preview"),
    ) {
        if (activeStyle == CaptionAnimationStyle.STATIC) {
            Text(
                text = cue?.text ?: fallbackText,
                fontFamily = fontFamily,
                fontSize = style.fontSizeSp.sp,
                lineHeight = (style.fontSizeSp * 1.38f).sp,
                color = Color(style.textColorArgb),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        } else {
            val previewCue = cue ?: SrtCue(
                index = 0,
                startMs = 0L,
                endMs = 4_000L,
                text = fallbackText,
            )
            val safePlayhead = if (cue != null) playheadMs else (playheadMs % 4_000L)
            val frame = remember(previewCue, safePlayhead, activeStyle) {
                AnimatedCaptionEngine.computeCueFrame(previewCue, safePlayhead, activeStyle)
            }
            val highlightColor = Color(style.highlightColorArgb)
            val baseColor = Color(style.textColorArgb)
            val wordBoxTextColor = Color(
                AnimatedCaptionEngine.contrastInkOnColor(style.highlightColorArgb)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                frame.words.forEachIndexed { idx, word ->
                    val isActive = idx == frame.activeWordIndex
                    val isSpoken = idx < frame.activeWordIndex

                    when (activeStyle) {
                        CaptionAnimationStyle.WORD_BOX -> {
                            Surface(
                                color = if (isActive) highlightColor else Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = fontFamily,
                                    fontSize = style.fontSizeSp.sp,
                                    lineHeight = (style.fontSizeSp * 1.3f).sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isActive) wordBoxTextColor else baseColor,
                                    modifier = Modifier.padding(
                                        horizontal = if (isActive) 6.dp else 1.dp,
                                        vertical = 1.dp,
                                    ),
                                )
                            }
                        }

                        CaptionAnimationStyle.KARAOKE_GLOW -> {
                            Text(
                                text = word,
                                fontFamily = fontFamily,
                                fontSize = style.fontSizeSp.sp,
                                lineHeight = (style.fontSizeSp * 1.35f).sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = when {
                                    isActive -> highlightColor
                                    isSpoken -> highlightColor.copy(alpha = 0.88f)
                                    else -> baseColor.copy(alpha = 0.72f)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    shadow = if (isActive) {
                                        Shadow(color = highlightColor, blurRadius = 14f)
                                    } else {
                                        null
                                    }
                                ),
                            )
                        }

                        CaptionAnimationStyle.POP_BOUNCE -> {
                            val tokenScale = if (isActive) frame.bounceScale else 1.0f
                            Text(
                                text = word,
                                fontFamily = fontFamily,
                                fontSize = style.fontSizeSp.sp,
                                lineHeight = (style.fontSizeSp * 1.35f).sp,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isActive) highlightColor else baseColor,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = tokenScale
                                    scaleY = tokenScale
                                },
                            )
                        }

                        CaptionAnimationStyle.STATIC -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun LiveWatermarkOverlayPreview(
    config: WatermarkConfig,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled) return
    val handle = config.text.trim()
    if (handle.isEmpty() && config.logoUriString.isNullOrBlank()) return

    val context = LocalContext.current
    var logoBitmap by remember(config.logoUriString) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(config.logoUriString) {
        logoBitmap = withContext(Dispatchers.IO) {
            config.logoUriString?.let { uriStr ->
                SharedPreferencesWatermarkStore.decodeSampledBitmap(
                    context = context,
                    uri = Uri.parse(uriStr),
                    maxDimPx = 96,
                )
            }
        }
    }

    val scale = config.scale.coerceIn(0.6f, 1.6f)
    Surface(
        color = Obsidian950.copy(alpha = 0.74f),
        shape = CircleShape,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
        modifier = modifier
            .padding(8.dp)
            .alpha(config.opacity.coerceIn(0.2f, 1f))
            .testTag("timeline_watermark_live_overlay"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = (8f * scale).dp, vertical = (4f * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp),
        ) {
            logoBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = handle.ifBlank { "Channel watermark logo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size((18f * scale).dp)
                        .clip(CircleShape),
                )
            }
            if (handle.isNotEmpty()) {
                Text(
                    text = handle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (10.5f * scale).coerceIn(8f, 16f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptionAnimationControls(
    style: SubtitleStyleConfig,
    onUpdateStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Gold400,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.caption_anim_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CaptionAnimationStyle.entries.forEach { animOption ->
            val selected = style.captionAnimation == animOption
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onUpdateStyle { it.copy(captionAnimation = animOption) } }
                    .testTag("timeline_caption_anim_${animOption.name}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = animOption.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Gold300 else PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = animOption.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (style.captionAnimation != CaptionAnimationStyle.STATIC) {
        Text(
            text = stringResource(R.string.caption_highlight_color_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val highlightSwatches = listOf(
                "gold" to 0xFFF5C451L,
                "yellow" to 0xFFFFEA00L,
                "purple" to 0xFFC084FCL,
                "cyan" to 0xFF22D3EEL,
                "emerald" to 0xFF34D399L,
                "rose" to 0xFFFB7185L,
            )
            highlightSwatches.forEach { (key, argb) ->
                val isSelected = style.highlightColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) PureWhite else PurpleBorder,
                            shape = CircleShape,
                        )
                        .clickable { onUpdateStyle { it.copy(highlightColorArgb = argb) } }
                        .testTag("timeline_highlight_color_$key"),
                )
            }
        }
    }
}

@Composable
fun WatermarkToolsPanel(
    config: WatermarkConfig,
    onUpdateWatermark: ((WatermarkConfig) -> WatermarkConfig) -> Unit,
    onPickLogoClick: () -> Unit,
    onClearLogoClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BrandingWatermark,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.watermark_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.watermark_enable_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        }
        Switch(
            checked = config.enabled,
            onCheckedChange = { enabled -> onUpdateWatermark { it.copy(enabled = enabled) } },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Obsidian950,
                checkedTrackColor = Gold400,
                uncheckedTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_watermark_switch"),
        )
    }

    OutlinedTextField(
        value = config.text,
        onValueChange = { text -> onUpdateWatermark { it.copy(text = text) } },
        label = { Text(stringResource(R.string.watermark_text_label)) },
        placeholder = { Text(stringResource(R.string.watermark_text_hint)) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Gold400,
            unfocusedBorderColor = PurpleBorder,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedLabelColor = Gold300,
            unfocusedLabelColor = Slate400,
            cursorColor = Gold400,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_watermark_text_input"),
    )

    // Zero-permission Photo Picker logo selection + clear button
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onPickLogoClick,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold300),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("timeline_watermark_pick_logo_btn"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (config.logoUriString.isNullOrBlank()) {
                    stringResource(R.string.watermark_logo_pick_btn)
                } else {
                    stringResource(R.string.watermark_logo_change_btn)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (!config.logoUriString.isNullOrBlank()) {
            Surface(
                color = PurpleTintDark,
                shape = CircleShape,
                border = BorderStroke(1.dp, PurpleBorder),
            ) {
                IconButton(
                    onClick = onClearLogoClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_watermark_clear_logo_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.watermark_logo_clear_cd),
                        tint = PurpleAccent300,
                    )
                }
            }
        }
    }

    // 4 Corner Anchor Buttons
    Text(
        text = stringResource(R.string.watermark_position_label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WatermarkPosition.entries.forEach { pos ->
            val selected = config.position == pos
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onUpdateWatermark { it.copy(position = pos) } }
                    .testTag("timeline_watermark_pos_${pos.name}"),
            ) {
                Text(
                    text = pos.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Gold300 else Slate200,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
        }
    }

    // Opacity Slider
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.watermark_opacity_label),
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
            Text(
                text = "${(config.opacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
                modifier = Modifier.testTag("timeline_watermark_opacity_value"),
            )
        }
        Slider(
            value = config.opacity.coerceIn(0.2f, 1.0f),
            onValueChange = { alpha -> onUpdateWatermark { it.copy(opacity = alpha) } },
            valueRange = 0.2f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_watermark_opacity_slider"),
        )

        // Size Scale Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.watermark_scale_label),
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
            Text(
                text = String.format(Locale.US, "%.2fx", config.scale),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = PurpleAccent300,
                modifier = Modifier.testTag("timeline_watermark_scale_value"),
            )
        }
        Slider(
            value = config.scale.coerceIn(0.6f, 1.6f),
            onValueChange = { scale -> onUpdateWatermark { it.copy(scale = scale) } },
            valueRange = 0.6f..1.6f,
            colors = SliderDefaults.colors(
                thumbColor = PurpleAccent300,
                activeTrackColor = PurpleAccent400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_watermark_scale_slider"),
        )
    }
}
