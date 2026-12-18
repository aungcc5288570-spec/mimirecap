package com.example.data

import android.content.Context
import android.graphics.Color
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.CanvasAspectRatio
import com.example.model.CanvasBackgroundStyle
import com.example.model.CropSpec
import com.example.model.VideoScaleMode
import kotlin.math.abs

/**
 * Single-pass OpenGL ES 2.0 Media3 effect that enforces exact target MP4 dimensions
 * (e.g. 720x1280 / 1080x1920 for 9:16, 1280x720 / 1920x1080 for 16:9, 1080x1080 for 1:1)
 * while preserving the source video's true aspect ratio with zero stretching.
 *
 * Supports:
 * - VideoScaleMode.FIT: Proportional scaling inside canvas with BLUR_BACKGROUND, BLACK_BARS, or CUSTOM_COLOR bars.
 * - VideoScaleMode.CROP: Proportional center-fill scaling with clean edge cropping.
 */
@OptIn(UnstableApi::class)
class CanvasFrameGlEffect(
    private val canvasRatio: CanvasAspectRatio,
    private val scaleMode: VideoScaleMode,
    private val backgroundStyle: CanvasBackgroundStyle,
    private val cropSpec: CropSpec,
    private val sourceWidthHint: Int = 0,
    private val sourceHeightHint: Int = 0,
    private val targetLongEdgePx: Int = 0,
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        if (canvasRatio != CanvasAspectRatio.ORIGINAL) return false
        val hasCropOrZoom = cropSpec.left > 0.005f ||
            cropSpec.top > 0.005f ||
            cropSpec.right < 0.995f ||
            cropSpec.bottom < 0.995f ||
            abs(cropSpec.zoomScale - 1.0f) > 0.01f
        if (hasCropOrZoom) return false
        val target = CanvasLayoutMath.computeExportDimensions(
            canvasRatio = canvasRatio,
            sourceWidth = inputWidth,
            sourceHeight = inputHeight,
            targetLongEdgePx = targetLongEdgePx,
        )
        return target.width == inputWidth && target.height == inputHeight
    }

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return CanvasFrameShaderProgram(
            useHdr = useHdr,
            canvasRatio = canvasRatio,
            scaleMode = scaleMode,
            backgroundStyle = backgroundStyle,
            cropSpec = cropSpec,
            sourceWidthHint = sourceWidthHint,
            sourceHeightHint = sourceHeightHint,
            targetLongEdgePx = targetLongEdgePx,
        )
    }
}

@OptIn(UnstableApi::class)
private class CanvasFrameShaderProgram(
    useHdr: Boolean,
    private val canvasRatio: CanvasAspectRatio,
    private val scaleMode: VideoScaleMode,
    private val backgroundStyle: CanvasBackgroundStyle,
    private val cropSpec: CropSpec,
    private val sourceWidthHint: Int,
    private val sourceHeightHint: Int,
    private val targetLongEdgePx: Int,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var glProgram: GlProgram? = null
    private var inWidth: Int = 1280
    private var inHeight: Int = 720
    private var outWidth: Int = 1280
    private var outHeight: Int = 720
    private var glDstRect = floatArrayOf(0f, 0f, 1f, 1f)
    private var glFgSrcRect = floatArrayOf(0f, 0f, 1f, 1f)
    private var glBgCoverRect = floatArrayOf(0f, 0f, 1f, 1f)

    private val bgRgb: FloatArray = run {
        if (backgroundStyle == CanvasBackgroundStyle.BLACK_BARS) {
            floatArrayOf(0f, 0f, 0f)
        } else {
            val argb = cropSpec.canvasBackgroundArgb.toInt()
            floatArrayOf(
                Color.red(argb) / 255f,
                Color.green(argb) / 255f,
                Color.blue(argb) / 255f,
            )
        }
    }

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
                )
            }
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException.from(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        inWidth = inputWidth.coerceAtLeast(64)
        inHeight = inputHeight.coerceAtLeast(64)

        val dimHintW = if (sourceWidthHint >= 64) sourceWidthHint else inWidth
        val dimHintH = if (sourceHeightHint >= 64) sourceHeightHint else inHeight
        val exportSize = CanvasLayoutMath.computeExportDimensions(
            canvasRatio = canvasRatio,
            sourceWidth = dimHintW,
            sourceHeight = dimHintH,
            targetLongEdgePx = targetLongEdgePx,
        )
        outWidth = exportSize.width
        outHeight = exportSize.height

        val layout = CanvasLayoutMath.computeNormalizedLayout(
            sourceWidth = inWidth,
            sourceHeight = inHeight,
            targetWidth = outWidth,
            targetHeight = outHeight,
            scaleMode = scaleMode,
            cropSpec = cropSpec,
        )
        glDstRect = layout.toGlDstVec4()
        glFgSrcRect = layout.toGlFgSrcVec4()
        glBgCoverRect = layout.toGlBgCoverVec4()

        return Size(outWidth, outHeight)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatsUniform("uDstRect", glDstRect)
            program.setFloatsUniform("uFgSrcRect", glFgSrcRect)
            program.setFloatsUniform("uBgCoverRect", glBgCoverRect)
            program.setFloatsUniform(
                "uTexelSize",
                floatArrayOf(1f / inWidth.toFloat(), 1f / inHeight.toFloat()),
            )
            program.setFloatUniform(
                "uBgMode",
                if (backgroundStyle == CanvasBackgroundStyle.BLUR_BACKGROUND) 1f else 0f,
            )
            program.setFloatsUniform("uBgColor", bgRgb)
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException.from(e, presentationTimeUs)
        }
    }

    @Throws(VideoFrameProcessingException::class)
    override fun release() {
        super.release()
        try {
            glProgram?.delete()
            glProgram = null
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException.from(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(
                    aFramePosition.x * 0.5 + 0.5,
                    aFramePosition.y * 0.5 + 0.5
                );
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec4 uDstRect;
            uniform vec4 uFgSrcRect;
            uniform vec4 uBgCoverRect;
            uniform vec2 uTexelSize;
            uniform float uBgMode;
            uniform vec3 uBgColor;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;

                // Foreground proportional video region
                if (uv.x >= uDstRect.x && uv.x <= uDstRect.z &&
                    uv.y >= uDstRect.y && uv.y <= uDstRect.w) {
                    vec2 dstSpan = max(uDstRect.zw - uDstRect.xy, vec2(0.0001));
                    vec2 fgNorm = clamp((uv - uDstRect.xy) / dstSpan, vec2(0.0), vec2(1.0));
                    vec2 srcUv = mix(uFgSrcRect.xy, uFgSrcRect.zw, fgNorm);
                    gl_FragColor = texture2D(uTexSampler, srcUv);
                    return;
                }

                // Letterbox / Pillarbox area
                if (uBgMode < 0.5) {
                    gl_FragColor = vec4(uBgColor, 1.0);
                    return;
                }

                // Proportional cover UV + smooth multi-tap Gaussian backdrop blur
                vec2 bgUv = mix(uBgCoverRect.xy, uBgCoverRect.zw, clamp(uv, vec2(0.0), vec2(1.0)));
                vec2 s1 = uTexelSize * 7.0;
                vec2 s2 = uTexelSize * 16.0;
                vec2 s3 = uTexelSize * 28.0;

                vec4 acc = texture2D(uTexSampler, bgUv) * 0.14;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2( s1.x,  0.0), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.08;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2(-s1.x,  0.0), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.08;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2( 0.0,  s1.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.08;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2( 0.0, -s1.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.08;

                acc += texture2D(uTexSampler, clamp(bgUv + vec2( s2.x,  s2.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.07;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2(-s2.x,  s2.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.07;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2( s2.x, -s2.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.07;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2(-s2.x, -s2.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.07;

                acc += texture2D(uTexSampler, clamp(bgUv + vec2( s3.x,  s3.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.065;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2(-s3.x,  s3.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.065;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2( s3.x, -s3.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.065;
                acc += texture2D(uTexSampler, clamp(bgUv + vec2(-s3.x, -s3.y), uBgCoverRect.xy, uBgCoverRect.zw)) * 0.065;

                // Soft dark scrim so foreground frame + subtitles stand out clearly
                vec3 dimTint = vec3(0.03, 0.03, 0.05);
                gl_FragColor = vec4(mix(acc.rgb, dimTint, 0.34), 1.0);
            }
        """
    }
}
