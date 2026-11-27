package com.example.data

import android.content.Context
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
import com.example.model.CopyrightShieldConfig

/**
 * Single-pass OpenGL ES 2.0 Media3 effect implementing the Anti-Copyright Shield:
 * horizontal mirror flip, micro-zoom + rotation compensation (zero black corners),
 * Cinema LUT color channel grading, brightness/contrast shift, and edge vignette.
 *
 * Applied before Burmese subtitles, channel watermark, and hardsub blur mask so
 * user overlays remain crisp, upright, and un-mirrored.
 */
@OptIn(UnstableApi::class)
class CopyrightShieldGlEffect(
    private val config: CopyrightShieldConfig,
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !config.enabled
    }

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return CopyrightShieldShaderProgram(useHdr = useHdr, config = config)
    }
}

@OptIn(UnstableApi::class)
private class CopyrightShieldShaderProgram(
    useHdr: Boolean,
    private val config: CopyrightShieldConfig,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var glProgram: GlProgram? = null
    private var frameWidth: Int = 1280
    private var frameHeight: Int = 720
    private val params = CopyrightShieldEngine.computeShaderParams(config)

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
        frameWidth = inputWidth.coerceAtLeast(1)
        frameHeight = inputHeight.coerceAtLeast(1)
        return Size(frameWidth, frameHeight)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uMirror", if (params.mirrorHorizontal) 1f else 0f)
            program.setFloatUniform("uZoomScale", params.effectiveScale)
            program.setFloatUniform("uCosTheta", kotlin.math.cos(params.rotationRadians))
            program.setFloatUniform("uSinTheta", kotlin.math.sin(params.rotationRadians))
            program.setFloatsUniform(
                "uRgbGain",
                floatArrayOf(params.redGain, params.greenGain, params.blueGain),
            )
            program.setFloatUniform("uBrightness", params.brightnessShift)
            program.setFloatUniform("uContrast", params.contrastScale)
            program.setFloatUniform("uVignette", params.vignetteStrength)
            program.setFloatUniform(
                "uAspect",
                (frameWidth.toFloat() / frameHeight.toFloat().coerceAtLeast(1f)),
            )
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
            uniform float uMirror;
            uniform float uZoomScale;
            uniform float uCosTheta;
            uniform float uSinTheta;
            uniform vec3 uRgbGain;
            uniform float uBrightness;
            uniform float uContrast;
            uniform float uVignette;
            uniform float uAspect;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;
                if (uMirror > 0.5) {
                    uv.x = 1.0 - uv.x;
                }

                // Centered aspect-aware rotation + zoom so edges stay filled cleanly
                vec2 centered = uv - vec2(0.5);
                centered.x *= uAspect;
                vec2 rotated = vec2(
                    centered.x * uCosTheta - centered.y * uSinTheta,
                    centered.x * uSinTheta + centered.y * uCosTheta
                );
                rotated.x /= max(uAspect, 0.01);
                vec2 transformedUv = clamp((rotated / max(uZoomScale, 1.0)) + vec2(0.5), vec2(0.0), vec2(1.0));

                vec4 sampleColor = texture2D(uTexSampler, transformedUv);
                vec3 graded = (sampleColor.rgb - vec3(0.5)) * uContrast + vec3(0.5) + vec3(uBrightness);
                graded *= uRgbGain;

                if (uVignette > 0.005) {
                    float dist = length((vTexSamplingCoord - vec2(0.5)) * vec2(1.414));
                    float vigFactor = 1.0 - smoothstep(0.45, 1.05, dist) * uVignette;
                    graded *= vigFactor;
                }

                gl_FragColor = vec4(clamp(graded, vec3(0.0), vec3(1.0)), sampleColor.a);
            }
        """
    }
}
