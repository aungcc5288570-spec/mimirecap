package com.example.data

import com.example.model.CanvasAspectRatio
import com.example.model.CropSpec
import com.example.model.VideoScaleMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ExportSize(
    val width: Int,
    val height: Int,
) {
    val aspectRatio: Float
        get() = width.toFloat() / height.toFloat().coerceAtLeast(1f)
}

/**
 * Unified top-down normalized coordinates in [0..1] shared between
 * Compose Preview (TextureView matrix + Blur backdrop) and Media3 OpenGL Export.
 */
data class NormalizedCanvasLayout(
    // Destination box inside output canvas (top-down [0..1])
    val dstLeft: Float,
    val dstTop: Float,
    val dstRight: Float,
    val dstBottom: Float,
    // Source sampling window for crisp proportional foreground video (top-down [0..1])
    val fgSrcLeft: Float,
    val fgSrcTop: Float,
    val fgSrcRight: Float,
    val fgSrcBottom: Float,
    // Source cover sampling window for proportional blurred backdrop (top-down [0..1])
    val bgCoverLeft: Float,
    val bgCoverTop: Float,
    val bgCoverRight: Float,
    val bgCoverBottom: Float,
) {
    val dstWidthFraction: Float
        get() = (dstRight - dstLeft).coerceIn(0.01f, 1f)

    val dstHeightFraction: Float
        get() = (dstBottom - dstTop).coerceIn(0.01f, 1f)

    /**
     * Converts top-down UI Y into OpenGL ES bottom-up texture coordinate space (0 = bottom, 1 = top).
     */
    fun toGlDstVec4(): FloatArray = floatArrayOf(
        dstLeft,
        (1f - dstBottom).coerceIn(0f, 1f),
        dstRight,
        (1f - dstTop).coerceIn(0f, 1f),
    )

    fun toGlFgSrcVec4(): FloatArray = floatArrayOf(
        fgSrcLeft,
        (1f - fgSrcBottom).coerceIn(0f, 1f),
        fgSrcRight,
        (1f - fgSrcTop).coerceIn(0f, 1f),
    )

    fun toGlBgCoverVec4(): FloatArray = floatArrayOf(
        bgCoverLeft,
        (1f - bgCoverBottom).coerceIn(0f, 1f),
        bgCoverRight,
        (1f - bgCoverTop).coerceIn(0f, 1f),
    )
}

object CanvasLayoutMath {

    private const val MAX_EXPORT_DIM = 1920
    private const val MAX_UPSCALE_DIM = 3840

    /**
     * Returns true visual display dimensions accounting for 90/270-degree container rotation metadata.
     */
    fun computeDisplayDimensions(
        rawWidth: Int,
        rawHeight: Int,
        rotationDegrees: Int,
    ): Pair<Int, Int> {
        val w = rawWidth.coerceAtLeast(1)
        val h = rawHeight.coerceAtLeast(1)
        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        return if (normalizedRot == 90 || normalizedRot == 270) {
            h to w
        } else {
            w to h
        }
    }

    fun resolveCanvasAspectRatio(
        canvasRatio: CanvasAspectRatio,
        sourceWidth: Int,
        sourceHeight: Int,
    ): Float {
        return canvasRatio.resolveRatio(sourceWidth, sourceHeight)
    }

    /**
     * Computes exact even-aligned MP4 export resolution matching the selected aspect ratio:
     * - 9:16 -> 720x1280 or 1080x1920
     * - 16:9 -> 1280x720 or 1920x1080
     * - 1:1 -> 720x720 or 1080x1080
     * - 4:5 -> 720x900 or 1080x1350
     * - Original -> proportional even-aligned size capped safely at 1920px max edge
     */
    fun computeExportDimensions(
        canvasRatio: CanvasAspectRatio,
        sourceWidth: Int,
        sourceHeight: Int,
        targetLongEdgePx: Int = 0,
    ): ExportSize {
        val safeW = sourceWidth.coerceAtLeast(64)
        val safeH = sourceHeight.coerceAtLeast(64)
        if (targetLongEdgePx > 0) {
            val desiredLongEdge = makeEven(targetLongEdgePx.coerceIn(720, MAX_UPSCALE_DIM))
            return when (canvasRatio) {
                CanvasAspectRatio.RATIO_16_9 -> ExportSize(
                    width = desiredLongEdge,
                    height = makeEven((desiredLongEdge * 9f / 16f).roundToInt()),
                )
                CanvasAspectRatio.RATIO_9_16 -> ExportSize(
                    width = makeEven((desiredLongEdge * 9f / 16f).roundToInt()),
                    height = desiredLongEdge,
                )
                CanvasAspectRatio.RATIO_1_1 -> ExportSize(desiredLongEdge, desiredLongEdge)
                CanvasAspectRatio.RATIO_4_5 -> ExportSize(
                    width = makeEven((desiredLongEdge * 4f / 5f).roundToInt()),
                    height = desiredLongEdge,
                )
                CanvasAspectRatio.ORIGINAL -> {
                    val maxSrc = max(safeW, safeH).toFloat()
                    val scale = desiredLongEdge.toFloat() / maxSrc
                    val evenW = makeEven((safeW * scale).roundToInt().coerceAtLeast(64))
                    val evenH = makeEven((safeH * scale).roundToInt().coerceAtLeast(64))
                    ExportSize(evenW, evenH)
                }
            }
        }
        val minSrc = min(safeW, safeH)
        val maxSrc = max(safeW, safeH)
        val use720pTier = minSrc <= 720 && maxSrc <= 1280

        return when (canvasRatio) {
            CanvasAspectRatio.RATIO_16_9 -> if (use720pTier) ExportSize(1280, 720) else ExportSize(1920, 1080)
            CanvasAspectRatio.RATIO_9_16 -> if (use720pTier) ExportSize(720, 1280) else ExportSize(1080, 1920)
            CanvasAspectRatio.RATIO_1_1 -> if (use720pTier) ExportSize(720, 720) else ExportSize(1080, 1080)
            CanvasAspectRatio.RATIO_4_5 -> if (use720pTier) ExportSize(720, 900) else ExportSize(1080, 1350)
            CanvasAspectRatio.ORIGINAL -> {
                val scale = if (maxSrc > MAX_EXPORT_DIM) {
                    MAX_EXPORT_DIM.toFloat() / maxSrc.toFloat()
                } else {
                    1f
                }
                val evenW = makeEven((safeW * scale).roundToInt().coerceAtLeast(64))
                val evenH = makeEven((safeH * scale).roundToInt().coerceAtLeast(64))
                ExportSize(evenW, evenH)
            }
        }
    }

    /**
     * Computes proportional non-stretched destination rect & source sampling UV rects
     * for both FIT (letterbox / blurred bars) and CROP (proportional center-fill) modes.
     */
    fun computeNormalizedLayout(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int,
        targetHeight: Int,
        scaleMode: VideoScaleMode,
        cropSpec: CropSpec,
    ): NormalizedCanvasLayout {
        val safeSrcW = sourceWidth.coerceAtLeast(1).toFloat()
        val safeSrcH = sourceHeight.coerceAtLeast(1).toFloat()
        val safeDstW = targetWidth.coerceAtLeast(1).toFloat()
        val safeDstH = targetHeight.coerceAtLeast(1).toFloat()

        val sourceAspect = safeSrcW / safeSrcH
        val canvasAspect = safeDstW / safeDstH

        val cropLeft = cropSpec.left.coerceIn(0f, 0.8f)
        val cropRight = cropSpec.right.coerceIn(cropLeft + 0.2f, 1f)
        val cropTop = cropSpec.top.coerceIn(0f, 0.8f)
        val cropBottom = cropSpec.bottom.coerceIn(cropTop + 0.2f, 1f)
        val cropWFrac = (cropRight - cropLeft).coerceIn(0.2f, 1f)
        val cropHFrac = (cropBottom - cropTop).coerceIn(0.2f, 1f)
        val cropCenterX = (cropLeft + cropRight) * 0.5f
        val cropCenterY = (cropTop + cropBottom) * 0.5f

        val zoom = cropSpec.zoomScale.coerceIn(1.0f, 2.5f)
        val zoomedWFrac = cropWFrac / zoom
        val zoomedHFrac = cropHFrac / zoom
        val zoomedLeft = (cropCenterX - zoomedWFrac * 0.5f).coerceIn(0f, 1f - zoomedWFrac)
        val zoomedTop = (cropCenterY - zoomedHFrac * 0.5f).coerceIn(0f, 1f - zoomedHFrac)

        // Effective visual aspect ratio of the cropped region on screen
        val croppedAspect = sourceAspect * (cropWFrac / cropHFrac)

        // Proportional Cover window for Blur Background (never stretches backdrop video)
        val coverSrc = computeCoverSubRect(
            baseLeft = zoomedLeft,
            baseTop = zoomedTop,
            baseWidth = zoomedWFrac,
            baseHeight = zoomedHFrac,
            contentAspect = croppedAspect,
            targetAspect = canvasAspect,
        )

        return when (scaleMode) {
            VideoScaleMode.FIT -> {
                val dstWFrac: Float
                val dstHFrac: Float
                if (croppedAspect >= canvasAspect) {
                    dstWFrac = 1f
                    dstHFrac = (canvasAspect / croppedAspect).coerceIn(0.05f, 1f)
                } else {
                    dstWFrac = (croppedAspect / canvasAspect).coerceIn(0.05f, 1f)
                    dstHFrac = 1f
                }
                val dstLeft = (1f - dstWFrac) * 0.5f
                val dstTop = (1f - dstHFrac) * 0.5f
                NormalizedCanvasLayout(
                    dstLeft = dstLeft,
                    dstTop = dstTop,
                    dstRight = dstLeft + dstWFrac,
                    dstBottom = dstTop + dstHFrac,
                    fgSrcLeft = zoomedLeft,
                    fgSrcTop = zoomedTop,
                    fgSrcRight = zoomedLeft + zoomedWFrac,
                    fgSrcBottom = zoomedTop + zoomedHFrac,
                    bgCoverLeft = coverSrc.left,
                    bgCoverTop = coverSrc.top,
                    bgCoverRight = coverSrc.right,
                    bgCoverBottom = coverSrc.bottom,
                )
            }

            VideoScaleMode.CROP -> {
                NormalizedCanvasLayout(
                    dstLeft = 0f,
                    dstTop = 0f,
                    dstRight = 1f,
                    dstBottom = 1f,
                    fgSrcLeft = coverSrc.left,
                    fgSrcTop = coverSrc.top,
                    fgSrcRight = coverSrc.right,
                    fgSrcBottom = coverSrc.bottom,
                    bgCoverLeft = coverSrc.left,
                    bgCoverTop = coverSrc.top,
                    bgCoverRight = coverSrc.right,
                    bgCoverBottom = coverSrc.bottom,
                )
            }
        }
    }

    private data class RectF4(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    )

    private fun computeCoverSubRect(
        baseLeft: Float,
        baseTop: Float,
        baseWidth: Float,
        baseHeight: Float,
        contentAspect: Float,
        targetAspect: Float,
    ): RectF4 {
        val cx = baseLeft + baseWidth * 0.5f
        val cy = baseTop + baseHeight * 0.5f

        val outW: Float
        val outH: Float
        if (contentAspect > targetAspect) {
            // Content is wider than target -> crop horizontally to match targetAspect proportionally
            outW = baseWidth * (targetAspect / contentAspect).coerceIn(0.05f, 1f)
            outH = baseHeight
        } else {
            // Content is taller than target -> crop vertically to match targetAspect proportionally
            outW = baseWidth
            outH = baseHeight * (contentAspect / targetAspect).coerceIn(0.05f, 1f)
        }
        val left = (cx - outW * 0.5f).coerceIn(0f, 1f - outW)
        val top = (cy - outH * 0.5f).coerceIn(0f, 1f - outH)
        return RectF4(
            left = left,
            top = top,
            right = left + outW,
            bottom = top + outH,
        )
    }

    private fun makeEven(value: Int): Int {
        val rounded = if (value % 2 == 0) value else value - 1
        return rounded.coerceAtLeast(64)
    }
}
