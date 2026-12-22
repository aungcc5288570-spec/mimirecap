package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnimatedCaptionEngine
import com.example.data.SharedPreferencesWatermarkStore
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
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
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    isDragHighlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (!style.enabled) return
    val activeStyle = style.captionAnimation
    val borderColor = Color(style.borderColorArgb)
    val density = LocalDensity.current
    val baseShadow = if (style.shadowEnabled) {
        remember {
            Shadow(
                color = Color.Black.copy(alpha = 0.88f),
                offset = Offset(0f, 2f),
                blurRadius = 4f,
            )
        }
    } else {
        null
    }
    val mainWeight = if (style.boldText) FontWeight.Bold else FontWeight.Medium
    val activeWeight = if (style.boldText) FontWeight.ExtraBold else FontWeight.SemiBold
    val letterSpacingUnit = style.letterSpacingSp.coerceIn(0f, 4f).sp
    val effectiveBgColor = if (style.showBackgroundBox) Color(style.backgroundColorArgb) else Color.Transparent
    val dragOutline = if (isDragHighlighted) {
        BorderStroke(1.2.dp, Gold400.copy(alpha = 0.85f))
    } else {
        null
    }

    val previewCue = cue ?: SrtCue(
        index = 0,
        startMs = 0L,
        endMs = 4_000L,
        text = fallbackText,
    )
    val bilingualLines = remember(previewCue.text, previewCue.secondaryText, style.languageMode, style.secondaryLineOnTop) {
        AnimatedCaptionEngine.resolveCueLinesForDisplay(
            cue = previewCue,
            languageMode = style.languageMode,
            secondaryLineOnTop = style.secondaryLineOnTop,
        )
    }
    val primaryDisplayText = if (bilingualLines.topIsSecondary) {
        bilingualLines.bottomLine ?: bilingualLines.topLine
    } else {
        bilingualLines.topLine
    }
    val secondaryDisplayText = if (bilingualLines.topIsSecondary) {
        bilingualLines.topLine
    } else {
        bilingualLines.bottomLine
    }
    val hasTwoLines = bilingualLines.bottomLine != null

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth(AnimatedCaptionEngine.SUBTITLE_BAR_WIDTH_FRACTION)
            .padding(vertical = 2.dp),
    ) {
        if (isDragHighlighted) {
            Surface(
                color = Gold400.copy(alpha = 0.92f),
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = null,
                        tint = Obsidian950,
                        modifier = Modifier.size(10.dp),
                    )
                    Text(
                        text = stringResource(R.string.subtitle_drag_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        fontWeight = FontWeight.Bold,
                        color = Obsidian950,
                    )
                }
            }
        }

        Surface(
            color = effectiveBgColor,
            shape = RoundedCornerShape(style.backgroundCornerRadiusDp.dp),
            border = dragOutline,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("timeline_subtitle_preview"),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val maxTextWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(32f)
                val strokePadPx = with(density) { (style.borderSizePx.coerceIn(0f, 8f) * 1.9f).dp.toPx() }
                val secondaryTextColor = Color(
                    AnimatedCaptionEngine.resolveAutoColorArgb(
                        mode = style.autoColorMode,
                        cueIndex = previewCue.index + 2,
                        wordIndex = 0,
                        fallbackArgb = style.secondaryTextColorArgb,
                    )
                )
                val secondaryFontDesired = (style.fontSizeSp * style.secondaryFontSizeScale.coerceIn(0.6f, 1.0f)).coerceIn(8f, 26f)

                @Composable
                fun RenderSecondaryLine(text: String) {
                    val formatted = remember(text, style.emphasizeUppercaseEnglish) {
                        AnimatedCaptionEngine.formatWordForDisplay(text, style.emphasizeUppercaseEnglish)
                    }
                    val fittedSecSp = rememberAutoFitSingleLineFontSizeSp(
                        textForMeasure = formatted,
                        fontFamily = fontFamily,
                        desiredFontSizeSp = secondaryFontDesired,
                        minFontSizeSp = 6.5f,
                        fontWeight = mainWeight,
                        availableWidthPx = maxTextWidthPx,
                        extraReservedPx = strokePadPx + 4f,
                    )
                    OutlinedCaptionText(
                        text = formatted,
                        fontFamily = fontFamily,
                        fontSize = fittedSecSp.sp,
                        lineHeight = (fittedSecSp * 1.24f).sp,
                        fillColor = secondaryTextColor,
                        borderColor = borderColor,
                        borderSizePx = (style.borderSizePx * 0.85f),
                        fontWeight = mainWeight,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        shadow = baseShadow,
                        letterSpacing = letterSpacingUnit,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(style.lineGapDp.coerceIn(0f, 10f).dp),
                ) {
                    if (hasTwoLines && style.secondaryLineOnTop && secondaryDisplayText != null) {
                        RenderSecondaryLine(secondaryDisplayText)
                    }

                if (activeStyle == CaptionAnimationStyle.STATIC) {
                    val staticText = remember(primaryDisplayText, style.emphasizeUppercaseEnglish) {
                        val singleLine = AnimatedCaptionEngine.normalizeSingleLineText(primaryDisplayText)
                        AnimatedCaptionEngine.formatWordForDisplay(
                            word = singleLine,
                            emphasizeUppercaseEnglish = style.emphasizeUppercaseEnglish,
                        )
                    }
                    val fittedFontSizeSp = rememberAutoFitSingleLineFontSizeSp(
                        textForMeasure = staticText,
                        fontFamily = fontFamily,
                        desiredFontSizeSp = style.fontSizeSp,
                        minFontSizeSp = 7.5f,
                        fontWeight = mainWeight,
                        availableWidthPx = maxTextWidthPx,
                        extraReservedPx = strokePadPx + 4f,
                    )
                    if (style.autoColorMode == com.example.model.AutoColorPaletteMode.AUTO_RAINBOW_WORDS) {
                        val staticWords = remember(staticText) {
                            AnimatedCaptionEngine.tokenizeForAnimation(staticText)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            staticWords.forEachIndexed { idx, w ->
                                val wColor = Color(
                                    AnimatedCaptionEngine.resolveAutoColorArgb(
                                        mode = style.autoColorMode,
                                        cueIndex = previewCue.index,
                                        wordIndex = idx,
                                        fallbackArgb = style.textColorArgb,
                                    )
                                )
                                OutlinedCaptionText(
                                    text = w,
                                    fontFamily = fontFamily,
                                    fontSize = fittedFontSizeSp.sp,
                                    lineHeight = (fittedFontSizeSp * 1.28f).sp,
                                    fillColor = wColor,
                                    borderColor = borderColor,
                                    borderSizePx = style.borderSizePx,
                                    fontWeight = mainWeight,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    shadow = baseShadow,
                                    letterSpacing = letterSpacingUnit,
                                )
                            }
                        }
                    } else {
                        val lineFill = Color(
                            AnimatedCaptionEngine.resolveAutoColorArgb(
                                mode = style.autoColorMode,
                                cueIndex = previewCue.index,
                                wordIndex = 0,
                                fallbackArgb = style.textColorArgb,
                            )
                        )
                        OutlinedCaptionText(
                            text = staticText,
                            fontFamily = fontFamily,
                            fontSize = fittedFontSizeSp.sp,
                            lineHeight = (fittedFontSizeSp * 1.28f).sp,
                            fillColor = lineFill,
                            borderColor = borderColor,
                            borderSizePx = style.borderSizePx,
                            fontWeight = mainWeight,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            shadow = baseShadow,
                            letterSpacing = letterSpacingUnit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    val animCue = previewCue.copy(text = primaryDisplayText)
                    val safePlayhead = if (cue != null) playheadMs else (playheadMs % 4_000L)
                    val frame = remember(
                        animCue,
                        safePlayhead,
                        activeStyle,
                        style.phraseGrouping,
                        style.highlightScaleMultiplier,
                    ) {
                        AnimatedCaptionEngine.computeCueFrame(animCue, safePlayhead, style)
                    }
                    val rawWords = if (activeStyle == CaptionAnimationStyle.WORD_REVEAL) {
                        val revealLimit = (frame.visibleActiveWordIndex + 1).coerceIn(1, frame.visibleWords.size.coerceAtLeast(1))
                        frame.visibleWords.take(revealLimit)
                    } else {
                        frame.visibleWords
                    }
                    val displayWords = remember(rawWords, style.emphasizeUppercaseEnglish) {
                        rawWords.map { word ->
                            AnimatedCaptionEngine.formatWordForDisplay(word, style.emphasizeUppercaseEnglish)
                        }
                    }
                    val joinedForMeasure = remember(displayWords) {
                        displayWords.joinToString(separator = " ")
                    }
                    val tokenSpacingDp = 4.dp
                    val tokenSpacingPx = with(density) { tokenSpacingDp.toPx() }
                    val wordBoxExtraPx = if (
                        activeStyle == CaptionAnimationStyle.WORD_BOX ||
                        activeStyle == CaptionAnimationStyle.KARAOKE_POP_PILL
                    ) {
                        with(density) { 14.dp.toPx() }
                    } else {
                        0f
                    }
                    val bounceExtraPx = if (
                        activeStyle == CaptionAnimationStyle.POP_BOUNCE ||
                        activeStyle == CaptionAnimationStyle.HORMOZI_PUNCH ||
                        activeStyle == CaptionAnimationStyle.KARAOKE_POP_PILL
                    ) {
                        maxTextWidthPx * 0.08f
                    } else {
                        0f
                    }
                    val reservedPx = strokePadPx +
                        (displayWords.size - 1).coerceAtLeast(0) * tokenSpacingPx +
                        wordBoxExtraPx +
                        bounceExtraPx +
                        6f

                    val fittedFontSizeSp = rememberAutoFitSingleLineFontSizeSp(
                        textForMeasure = joinedForMeasure,
                        fontFamily = fontFamily,
                        desiredFontSizeSp = style.fontSizeSp,
                        minFontSizeSp = 7.5f,
                        fontWeight = FontWeight.ExtraBold,
                        availableWidthPx = maxTextWidthPx,
                        extraReservedPx = reservedPx,
                    )
                    val highlightColor = Color(style.highlightColorArgb)
                    val baseColor = Color(
                        AnimatedCaptionEngine.resolveAutoColorArgb(
                            mode = style.autoColorMode,
                            cueIndex = previewCue.index,
                            wordIndex = 0,
                            fallbackArgb = style.textColorArgb,
                        )
                    )
                    val wordBoxTextColor = Color(
                        AnimatedCaptionEngine.contrastInkOnColor(style.highlightColorArgb)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tokenSpacingDp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        displayWords.forEachIndexed { idx, word ->
                            val isActive = idx == frame.visibleActiveWordIndex
                            val isSpoken = idx < frame.visibleActiveWordIndex
                            val wordBaseArgb = AnimatedCaptionEngine.resolveAutoColorArgb(
                                mode = style.autoColorMode,
                                cueIndex = previewCue.index,
                                wordIndex = idx,
                                fallbackArgb = style.textColorArgb,
                            )
                            val wordHighlightArgb = if (style.autoColorMode == com.example.model.AutoColorPaletteMode.SINGLE_COLOR) {
                                style.highlightColorArgb
                            } else {
                                wordBaseArgb
                            }
                            val wordBaseColor = Color(wordBaseArgb)
                            val wordHighlightColor = Color(wordHighlightArgb)
                            val wordBoxColor = Color(AnimatedCaptionEngine.contrastInkOnColor(wordHighlightArgb))

                            when (activeStyle) {
                                CaptionAnimationStyle.WORD_BOX -> {
                                    Surface(
                                        color = if (isActive) wordHighlightColor else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        OutlinedCaptionText(
                                            text = word,
                                            fontFamily = fontFamily,
                                            fontSize = fittedFontSizeSp.sp,
                                            lineHeight = (fittedFontSizeSp * 1.25f).sp,
                                            fillColor = if (isActive) wordBoxColor else wordBaseColor,
                                            borderColor = borderColor,
                                            borderSizePx = if (isActive) 0f else style.borderSizePx,
                                            fontWeight = if (isActive) activeWeight else mainWeight,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                            shadow = if (isActive) null else baseShadow,
                                            letterSpacing = letterSpacingUnit,
                                            modifier = Modifier.padding(
                                                horizontal = if (isActive) 6.dp else 1.dp,
                                                vertical = 1.dp,
                                            ),
                                        )
                                    }
                                }

                                CaptionAnimationStyle.KARAOKE_GLOW -> {
                                    OutlinedCaptionText(
                                        text = word,
                                        fontFamily = fontFamily,
                                        fontSize = fittedFontSizeSp.sp,
                                        lineHeight = (fittedFontSizeSp * 1.25f).sp,
                                        fillColor = when {
                                            isActive -> wordHighlightColor
                                            isSpoken -> wordHighlightColor.copy(alpha = 0.88f)
                                            else -> wordBaseColor.copy(alpha = 0.78f)
                                        },
                                        borderColor = borderColor,
                                        borderSizePx = style.borderSizePx,
                                        fontWeight = if (isActive) activeWeight else mainWeight,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        shadow = if (isActive && style.shadowEnabled) {
                                            Shadow(color = wordHighlightColor, blurRadius = 14f)
                                        } else {
                                            baseShadow
                                        },
                                        letterSpacing = letterSpacingUnit,
                                    )
                                }

                                CaptionAnimationStyle.POP_BOUNCE -> {
                                    val tokenScale = if (isActive) frame.bounceScale else 1.0f
                                    OutlinedCaptionText(
                                        text = word,
                                        fontFamily = fontFamily,
                                        fontSize = fittedFontSizeSp.sp,
                                        lineHeight = (fittedFontSizeSp * 1.25f).sp,
                                        fillColor = if (isActive) wordHighlightColor else wordBaseColor,
                                        borderColor = borderColor,
                                        borderSizePx = style.borderSizePx,
                                        fontWeight = if (isActive) activeWeight else mainWeight,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        shadow = baseShadow,
                                        letterSpacing = letterSpacingUnit,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = tokenScale
                                            scaleY = tokenScale
                                        },
                                    )
                                }

                                CaptionAnimationStyle.HORMOZI_PUNCH,
                                CaptionAnimationStyle.WORD_REVEAL -> {
                                    val tokenScale = if (isActive) frame.bounceScale else 1.0f
                                    val slidePx = if (isActive) {
                                        with(density) { (frame.slideOffsetFraction * 7f).dp.toPx() }
                                    } else {
                                        0f
                                    }
                                    val fillColor = when {
                                        isActive -> wordHighlightColor
                                        isSpoken || activeStyle == CaptionAnimationStyle.WORD_REVEAL -> wordBaseColor
                                        else -> wordBaseColor.copy(alpha = 0.78f)
                                    }
                                    val weight = if (isActive || activeStyle == CaptionAnimationStyle.HORMOZI_PUNCH) {
                                        activeWeight
                                    } else {
                                        mainWeight
                                    }
                                    OutlinedCaptionText(
                                        text = word,
                                        fontFamily = fontFamily,
                                        fontSize = fittedFontSizeSp.sp,
                                        lineHeight = (fittedFontSizeSp * 1.25f).sp,
                                        fillColor = fillColor,
                                        borderColor = borderColor,
                                        borderSizePx = style.borderSizePx,
                                        fontWeight = weight,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        shadow = baseShadow,
                                        letterSpacing = letterSpacingUnit,
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = tokenScale
                                            scaleY = tokenScale
                                            translationY = slidePx
                                        },
                                    )
                                }

                                CaptionAnimationStyle.KARAOKE_POP_PILL -> {
                                    val tokenScale = if (isActive) frame.bounceScale else 1.0f
                                    val slidePx = if (isActive) {
                                        with(density) { (frame.slideOffsetFraction * 5f).dp.toPx() }
                                    } else {
                                        0f
                                    }
                                    Surface(
                                        color = if (isActive) wordHighlightColor else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = tokenScale
                                            scaleY = tokenScale
                                            translationY = slidePx
                                        },
                                    ) {
                                        OutlinedCaptionText(
                                            text = word,
                                            fontFamily = fontFamily,
                                            fontSize = fittedFontSizeSp.sp,
                                            lineHeight = (fittedFontSizeSp * 1.25f).sp,
                                            fillColor = when {
                                                isActive -> wordBoxColor
                                                isSpoken -> wordBaseColor
                                                else -> wordBaseColor.copy(alpha = 0.72f)
                                            },
                                            borderColor = borderColor,
                                            borderSizePx = if (isActive) 0f else style.borderSizePx,
                                            fontWeight = if (isActive) activeWeight else mainWeight,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip,
                                            shadow = if (isActive) null else baseShadow,
                                            letterSpacing = letterSpacingUnit,
                                            modifier = Modifier.padding(
                                                horizontal = if (isActive) 7.dp else 1.dp,
                                                vertical = 1.dp,
                                            ),
                                        )
                                    }
                                }

                                CaptionAnimationStyle.STATIC -> Unit
                            }
                        }
                    }
                }
                    if (hasTwoLines && !style.secondaryLineOnTop && secondaryDisplayText != null) {
                        RenderSecondaryLine(secondaryDisplayText)
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAutoFitSingleLineFontSizeSp(
    textForMeasure: String,
    fontFamily: FontFamily,
    desiredFontSizeSp: Float,
    minFontSizeSp: Float,
    fontWeight: FontWeight,
    availableWidthPx: Float,
    extraReservedPx: Float = 0f,
): Float {
    val textMeasurer = rememberTextMeasurer()
    val targetWidthPx = (availableWidthPx - extraReservedPx).coerceAtLeast(24f)
    return remember(
        textForMeasure,
        fontFamily,
        desiredFontSizeSp,
        minFontSizeSp,
        fontWeight,
        targetWidthPx,
    ) {
        if (textForMeasure.isBlank()) {
            desiredFontSizeSp
        } else {
            fun measureWidth(sp: Float): Float {
                val res = textMeasurer.measure(
                    text = textForMeasure,
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = sp.sp,
                        fontWeight = fontWeight,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(maxWidth = Int.MAX_VALUE),
                )
                return res.size.width.toFloat()
            }

            val desiredWidth = measureWidth(desiredFontSizeSp)
            if (desiredWidth <= targetWidthPx) {
                desiredFontSizeSp
            } else {
                var low = minFontSizeSp.coerceAtMost(desiredFontSizeSp)
                var high = desiredFontSizeSp
                var best = AnimatedCaptionEngine.computeAutoFitTextSize(
                    desiredSize = desiredFontSizeSp,
                    minSize = minFontSizeSp,
                    availableWidth = targetWidthPx,
                    measuredWidthAtDesired = desiredWidth,
                )
                repeat(6) {
                    if (measureWidth(best) <= targetWidthPx) {
                        low = best
                    } else {
                        high = best
                    }
                    best = (low + high) / 2f
                }
                if (measureWidth(best) <= targetWidthPx) best else low
            }
        }
    }
}

@Composable
private fun OutlinedCaptionText(
    text: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fillColor: Color,
    borderColor: Color,
    borderSizePx: Float,
    fontWeight: FontWeight = FontWeight.Bold,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
    softWrap: Boolean = false,
    overflow: TextOverflow = TextOverflow.Clip,
    shadow: Shadow? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val safeBorder = borderSizePx.coerceIn(0f, 8f)
    val baseStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        fontWeight = fontWeight,
        textAlign = textAlign,
        letterSpacing = letterSpacing,
    )
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (safeBorder > 0.1f) {
            val strokePx = with(density) { (safeBorder * 1.9f).dp.toPx() }
            Text(
                text = text,
                style = baseStyle.copy(
                    color = borderColor,
                    drawStyle = Stroke(
                        width = strokePx,
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round,
                    ),
                ),
                maxLines = maxLines,
                softWrap = softWrap,
                overflow = overflow,
            )
        }
        Text(
            text = text,
            style = baseStyle.copy(
                color = fillColor,
                shadow = shadow,
            ),
            maxLines = maxLines,
            softWrap = softWrap,
            overflow = overflow,
        )
    }
}

val SUBTITLE_COLOR_PRESETS: List<Pair<String, Long>> = listOf(
    "White" to 0xFFFFFFFFL,
    "Yellow" to 0xFFFFEA00L,
    "Green" to 0xFF34D399L,
    "Red" to 0xFFFF4D6DL,
    "Blue" to 0xFF38BDF8L,
    "Brown" to 0xFFC88A55L,
    "Pink" to 0xFFF472B6L,
    "Black" to 0xFF000000L,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleColorPickerRow(
    title: String,
    selectedArgb: Long,
    testTagPrefix: String,
    onSelectColor: (Long) -> Unit,
) {
    var showHexDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
            Surface(
                color = PurpleTintDark,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { showHexDialog = true }
                    .testTag("${testTagPrefix}_hex_btn"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(selectedArgb))
                            .border(1.dp, PureWhite.copy(alpha = 0.7f), CircleShape),
                    )
                    Text(
                        text = AnimatedCaptionEngine.formatHexColor(selectedArgb),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Colorize,
                        contentDescription = "Hex color picker",
                        tint = Gold400,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SUBTITLE_COLOR_PRESETS.forEach { (label, argb) ->
                val isSelected = (selectedArgb and 0x00FFFFFFL) == (argb and 0x00FFFFFFL)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectColor(argb) }
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .testTag("${testTagPrefix}_${label.lowercase(Locale.US)}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.2.dp,
                                color = if (isSelected) Gold400 else PurpleBorder,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(AnimatedCaptionEngine.contrastInkOnColor(argb)),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (isSelected) Gold300 else Slate400,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }

    if (showHexDialog) {
        HexColorPickerDialog(
            title = title,
            initialArgb = selectedArgb,
            onConfirmColor = { chosen ->
                onSelectColor(chosen)
                showHexDialog = false
            },
            onDismiss = { showHexDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HexColorPickerDialog(
    title: String,
    initialArgb: Long,
    onConfirmColor: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var hexText by remember(initialArgb) {
        mutableStateOf(AnimatedCaptionEngine.formatHexColor(initialArgb))
    }
    val parsedColor = remember(hexText) {
        AnimatedCaptionEngine.parseHexColorArgb(hexText)
    }
    val previewColor = parsedColor?.let { Color(it) } ?: Color(initialArgb)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Obsidian900,
        titleContentColor = PureWhite,
        textContentColor = Slate200,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.subtitle_hex_picker_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewColor)
                            .border(1.5.dp, Gold400, RoundedCornerShape(12.dp)),
                    )
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { hexText = it.uppercase(Locale.US) },
                        label = { Text(stringResource(R.string.subtitle_hex_input_label)) },
                        singleLine = true,
                        isError = parsedColor == null,
                        supportingText = if (parsedColor == null) {
                            {
                                Text(
                                    text = stringResource(R.string.subtitle_hex_invalid_error),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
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
                            .weight(1f)
                            .testTag("timeline_hex_color_input"),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val dialogSwatches = SUBTITLE_COLOR_PRESETS + listOf(
                        "Gold" to 0xFFF5C451L,
                        "Purple" to 0xFFA855F7L,
                    )
                    dialogSwatches.forEach { (label, argb) ->
                        Surface(
                            color = Obsidian950,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    hexText = AnimatedCaptionEngine.formatHexColor(argb)
                                }
                                .testTag("timeline_hex_preset_${label.lowercase(Locale.US)}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(1.dp, PureWhite.copy(alpha = 0.5f), CircleShape),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedColor?.let(onConfirmColor) },
                enabled = parsedColor != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier.testTag("timeline_hex_apply_btn"),
            ) {
                Text(
                    text = stringResource(R.string.subtitle_hex_apply_btn),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Slate200)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleFontSizePickerSheet(
    selectedSizePx: Int,
    fontFamily: FontFamily,
    onSelectSizePx: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sizes = remember { (12..28).toList() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Obsidian900,
        contentColor = PureWhite,
        modifier = Modifier.testTag("timeline_font_size_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.subtitle_font_size_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(sizes) { px ->
                    val isSelected = px == selectedSizePx
                    Surface(
                        color = if (isSelected) GoldTintDark else PurpleCardSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isSelected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .minimumInteractiveComponentSize()
                            .clickable {
                                onSelectSizePx(px)
                                onDismiss()
                            }
                            .testTag("timeline_font_size_option_$px"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = Obsidian950,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (isSelected) Gold400 else PurpleBorder),
                                ) {
                                    Text(
                                        text = "${px}px",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Gold300 else Slate200,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                                Text(
                                    text = "မြန်မာစာတန်း",
                                    fontFamily = fontFamily,
                                    fontSize = px.sp,
                                    color = if (isSelected) Gold300 else PureWhite,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Gold400,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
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
    var showHighlightHexDialog by remember { mutableStateOf(false) }
    val sampleFontFamily = remember(style.font) {
        FontFamily(Font(style.font.fontResId))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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

        // 1-Tap CapCut / Reels Templates
        Text(
            text = stringResource(R.string.capcut_presets_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Gold300,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CapCutCaptionPreset.entries.forEach { preset ->
                val isSelected = remember(style, preset) {
                    AnimatedCaptionEngine.applyCapCutPreset(style, preset) == style
                }
                Surface(
                    color = if (isSelected) GoldTintDark else Obsidian950,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, if (isSelected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .minimumInteractiveComponentSize()
                        .clickable {
                            onUpdateStyle { current ->
                                AnimatedCaptionEngine.applyCapCutPreset(current, preset)
                            }
                        }
                        .testTag("timeline_capcut_preset_${preset.name}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(preset.previewAccentArgb))
                                .border(1.dp, PureWhite.copy(alpha = 0.7f), CircleShape),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Gold300 else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isSelected) Gold400 else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Auto-looping Live CapCut Word Animation mini sample stage
        CapCutLiveSampleStage(
            style = style,
            fontFamily = sampleFontFamily,
        )

        // 6 Animation Modes (2 rows x 3 cards so labels stay spacious)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CaptionAnimationStyle.entries.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowItems.forEach { animOption ->
                        val selected = style.captionAnimation == animOption
                        Surface(
                            color = if (selected) GoldTintDark else Obsidian950,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onUpdateStyle { it.copy(captionAnimation = animOption, enabled = true) }
                                }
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
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (style.captionAnimation != CaptionAnimationStyle.STATIC) {
            // Phrase Grouping (Full / 3 Words / 2 Words / 1 Word)
            Text(
                text = stringResource(R.string.capcut_phrase_grouping_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CaptionPhraseGrouping.entries.forEach { group ->
                    val selected = style.phraseGrouping == group
                    Surface(
                        color = if (selected) GoldTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onUpdateStyle { it.copy(phraseGrouping = group) } }
                            .testTag("timeline_caption_group_${group.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Gold300 else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = group.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = if (selected) Gold400 else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Highlight Color Swatches + Hex Color Picker Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.caption_highlight_color_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
                Surface(
                    color = PurpleTintDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { showHighlightHexDialog = true }
                        .testTag("timeline_highlight_color_hex_btn"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(style.highlightColorArgb))
                                .border(1.dp, PureWhite.copy(alpha = 0.7f), CircleShape),
                        )
                        Text(
                            text = AnimatedCaptionEngine.formatHexColor(style.highlightColorArgb),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Colorize,
                            contentDescription = "Highlight hex color picker",
                            tint = Gold400,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val highlightSwatches = listOf(
                    "gold" to 0xFFF5C451L,
                    "yellow" to 0xFFFFEA00L,
                    "purple" to 0xFFC084FCL,
                    "cyan" to 0xFF22D3EEL,
                    "emerald" to 0xFF34D399L,
                    "rose" to 0xFFFB7185L,
                )
                highlightSwatches.forEach { (key, argb) ->
                    val isSelected = (style.highlightColorArgb and 0x00FFFFFFL) == (argb and 0x00FFFFFFL)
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
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(AnimatedCaptionEngine.contrastInkOnColor(argb)),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Pop Strength Slider for bounce-capable styles
            if (
                style.captionAnimation == CaptionAnimationStyle.POP_BOUNCE ||
                style.captionAnimation == CaptionAnimationStyle.HORMOZI_PUNCH ||
                style.captionAnimation == CaptionAnimationStyle.WORD_REVEAL ||
                style.captionAnimation == CaptionAnimationStyle.KARAOKE_POP_PILL
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.capcut_pop_strength_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", style.highlightScaleMultiplier),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.testTag("timeline_caption_pop_scale_value"),
                        )
                    }
                    Slider(
                        value = style.highlightScaleMultiplier.coerceIn(1.04f, 1.36f),
                        onValueChange = { scale ->
                            onUpdateStyle { it.copy(highlightScaleMultiplier = scale) }
                        },
                        valueRange = 1.04f..1.36f,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("timeline_caption_pop_scale_slider"),
                    )
                }
            }

            // ALL-CAPS English Toggle
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.capcut_uppercase_toggle),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = style.emphasizeUppercaseEnglish,
                        onCheckedChange = { checked ->
                            onUpdateStyle { it.copy(emphasizeUppercaseEnglish = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                            uncheckedTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("timeline_caption_uppercase_switch"),
                    )
                }
            }
        }
    }

    if (showHighlightHexDialog) {
        HexColorPickerDialog(
            title = stringResource(R.string.caption_highlight_color_label),
            initialArgb = style.highlightColorArgb,
            onConfirmColor = { chosen ->
                onUpdateStyle { it.copy(highlightColorArgb = chosen) }
                showHighlightHexDialog = false
            },
            onDismiss = { showHighlightHexDialog = false },
        )
    }
}

@Composable
internal fun CapCutLiveSampleStage(
    style: SubtitleStyleConfig,
    fontFamily: FontFamily,
) {
    val sampleCue = remember {
        SrtCue(
            index = 0,
            startMs = 0L,
            endMs = 3_200L,
            text = "ဒီအခန်းမှာ Watch This Now!",
            secondaryText = "Watch this exciting moment right now!",
        )
    }
    var loopPlayheadMs by remember { mutableLongStateOf(400L) }

    LaunchedEffect(style.captionAnimation, style.phraseGrouping) {
        while (true) {
            delay(45L)
            loopPlayheadMs = (loopPlayheadMs + 45L) % 3_200L
        }
    }

    val stageStyle = remember(style) {
        style.copy(
            enabled = true,
            fontSizeSp = style.fontSizeSp.coerceIn(13f, 20f),
        )
    }

    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_capcut_live_stage"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = PurpleTintDark,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = stringResource(R.string.capcut_live_stage_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = "${style.captionAnimation.label} • ${style.phraseGrouping.label}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Slate400,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentAlignment = Alignment.Center,
            ) {
                LiveAnimatedCaptionPreview(
                    cue = sampleCue,
                    fallbackText = sampleCue.text,
                    playheadMs = loopPlayheadMs,
                    style = stageStyle,
                    fontFamily = fontFamily,
                    isDragHighlighted = false,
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
