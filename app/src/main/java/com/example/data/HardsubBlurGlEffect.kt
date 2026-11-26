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
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode

/**
 * Region-scoped OpenGL ES 2.0 effect for Media3 Transformer export that applies a real
 * GPU multi-tap blur (BLUR_MASK) or censored pixelation (MOSAIC_PIXEL) inside the configured
 * hardsub mask bounds while passing pixels outside the mask rectangle untouched.
 */
@OptIn(UnstableApi::class)
class HardsubBlurGlEffect(
    private val config: HardsubMaskConfig,
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !config.enabled ||
            (config.mode != HardsubMaskMode.BLUR_MASK && config.mode != HardsubMaskMode.MOSAIC_PIXEL)
    }

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return HardsubBlurShaderProgram(useHdr = useHdr, config = config)
    }
}

@OptIn(UnstableApi::class)
private class HardsubBlurShaderProgram(
    useHdr: Boolean,
    private val config: HardsubMaskConfig,
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private var glProgram: GlProgram? = null
    private var frameWidth: Int = 1280
    private var frameHeight: Int = 720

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
            program.setFloatsUniform("uMaskRect", HardsubMaskEngine.computeGlUvRect(config))
            program.setFloatsUniform(
                "uTexelSize",
                floatArrayOf(1f / frameWidth.toFloat(), 1f / frameHeight.toFloat()),
            )
            program.setFloatUniform(
                "uMode",
                if (config.mode == HardsubMaskMode.MOSAIC_PIXEL) 1f else 0f,
            )
            program.setFloatUniform("uIntensity", config.intensity.coerceIn(0.3f, 1.0f))
            program.setFloatUniform("uSoftness", (config.cornerRadiusDp / 28f).coerceIn(0.02f, 0.35f))
            program.setFloatsUniform(
                "uResolution",
                floatArrayOf(frameWidth.toFloat(), frameHeight.toFloat()),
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
            uniform vec4 uMaskRect;
            uniform vec2 uTexelSize;
            uniform vec2 uResolution;
            uniform float uMode;
            uniform float uIntensity;
            uniform float uSoftness;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;
                vec4 baseSample = texture2D(uTexSampler, uv);

                if (uv.x < uMaskRect.x || uv.x > uMaskRect.z ||
                    uv.y < uMaskRect.y || uv.y > uMaskRect.w) {
                    gl_FragColor = baseSample;
                    return;
                }

                // Smooth edge feathering near mask border so transition looks natural
                vec2 rectSize = max(vec2(uMaskRect.z - uMaskRect.x, uMaskRect.w - uMaskRect.y), vec2(0.01));
                vec2 rel = (uv - uMaskRect.xy) / rectSize;
                float edgeDist = min(min(rel.x, 1.0 - rel.x), min(rel.y, 1.0 - rel.y));
                float feather = smoothstep(0.0, max(0.04, uSoftness * 0.45), edgeDist);

                vec4 maskedColor;
                if (uMode > 0.5) {
                    // Censored mosaic pixelation
                    float blockPx = mix(10.0, 26.0, uIntensity);
                    vec2 grid = max(uResolution / blockPx, vec2(8.0));
                    vec2 pixelUv = (floor(uv * grid) + 0.5) / grid;
                    pixelUv = clamp(pixelUv, uMaskRect.xy, uMaskRect.zw);
                    maskedColor = texture2D(uTexSampler, pixelUv);
                    maskedColor.rgb *= mix(0.92, 0.78, uIntensity);
                } else {
                    // Unrolled multi-ring Gaussian/Frosted Blur (ES 2.0 safe)
                    float step1 = mix(2.5, 9.0, uIntensity);
                    float step2 = step1 * 2.1;
                    vec2 o1 = uTexelSize * step1;
                    vec2 o2 = uTexelSize * step2;

                    vec4 acc = baseSample * 0.16;
                    acc += texture2D(uTexSampler, clamp(uv + vec2( o1.x,  0.0), uMaskRect.xy, uMaskRect.zw)) * 0.08;
                    acc += texture2D(uTexSampler, clamp(uv + vec2(-o1.x,  0.0), uMaskRect.xy, uMaskRect.zw)) * 0.08;
                    acc += texture2D(uTexSampler, clamp(uv + vec2( 0.0,  o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.08;
                    acc += texture2D(uTexSampler, clamp(uv + vec2( 0.0, -o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.08;

                    acc += texture2D(uTexSampler, clamp(uv + vec2( o1.x,  o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.06;
                    acc += texture2D(uTexSampler, clamp(uv + vec2(-o1.x,  o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.06;
                    acc += texture2D(uTexSampler, clamp(uv + vec2( o1.x, -o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.06;
                    acc += texture2D(uTexSampler, clamp(uv + vec2(-o1.x, -o1.y), uMaskRect.xy, uMaskRect.zw)) * 0.06;

                    acc += texture2D(uTexSampler, clamp(uv + vec2( o2.x,  o2.y), uMaskRect.xy, uMaskRect.zw)) * 0.07;
                    acc += texture2D(uTexSampler, clamp(uv + vec2(-o2.x,  o2.y), uMaskRect.xy, uMaskRect.zw)) * 0.07;
                    acc += texture2D(uTexSampler, clamp(uv + vec2( o2.x, -o2.y), uMaskRect.xy, uMaskRect.zw)) * 0.07;
                    acc += texture2D(uTexSampler, clamp(uv + vec2(-o2.x, -o2.y), uMaskRect.xy, uMaskRect.zw)) * 0.07;

                    // Subtle frosted dim so white subtitles inside blur never bleed through
                    vec3 frostedTint = vec3(0.05, 0.04, 0.09);
                    acc.rgb = mix(acc.rgb, frostedTint, 0.22 * uIntensity);
                    maskedColor = acc;
                }

                gl_FragColor = mix(baseSample, maskedColor, feather);
            }
        """
    }
}
