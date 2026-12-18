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
        return !config.enabled &&
            !config.bloodFilterEnabled &&
            !config.cinemaParallaxEnabled &&
            !config.smooth60FpsEnabled &&
            !config.aiSuperResEnabled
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
            val timeSec = (presentationTimeUs.coerceAtLeast(0L) / 1_000_000f)
            val applyZoomScale = if (config.enabled || params.cinemaParallaxEnabled) {
                params.effectiveScale
            } else {
                1f
            }
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uShieldEnabled", if (config.enabled) 1f else 0f)
            program.setFloatUniform("uMirror", if (config.enabled && params.mirrorHorizontal) 1f else 0f)
            program.setFloatUniform("uZoomScale", applyZoomScale)
            program.setFloatUniform(
                "uCosTheta",
                if (config.enabled) kotlin.math.cos(params.rotationRadians) else 1f,
            )
            program.setFloatUniform(
                "uSinTheta",
                if (config.enabled) kotlin.math.sin(params.rotationRadians) else 0f,
            )
            program.setFloatsUniform(
                "uRgbGain",
                if (config.enabled) {
                    floatArrayOf(params.redGain, params.greenGain, params.blueGain)
                } else {
                    floatArrayOf(1f, 1f, 1f)
                },
            )
            program.setFloatUniform("uBrightness", if (config.enabled) params.brightnessShift else 0f)
            program.setFloatUniform("uContrast", if (config.enabled) params.contrastScale else 1f)
            program.setFloatUniform("uVignette", if (config.enabled) params.vignetteStrength else 0f)
            program.setFloatUniform("uBloodFilter", if (params.bloodFilterEnabled) 1f else 0f)
            program.setFloatUniform("uBloodStrength", params.bloodFilterStrength)
            program.setFloatUniform("uParallaxEnabled", if (params.cinemaParallaxEnabled) 1f else 0f)
            program.setFloatUniform("uParallaxStrength", params.cinemaParallaxStrength)
            program.setFloatUniform("uSmoothMotion", if (params.smooth60FpsEnabled) 1f else 0f)
            program.setFloatUniform("uSuperResEnabled", if (params.aiSuperResEnabled) 1f else 0f)
            program.setFloatUniform("uSuperResStrength", params.superResStrength)
            program.setFloatUniform("uDeblockStrength", params.deblockDenoiseStrength)
            program.setFloatsUniform(
                "uTexelSize",
                floatArrayOf(1f / frameWidth.toFloat(), 1f / frameHeight.toFloat()),
            )
            program.setFloatUniform("uTimeSec", timeSec)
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
            uniform float uShieldEnabled;
            uniform float uMirror;
            uniform float uZoomScale;
            uniform float uCosTheta;
            uniform float uSinTheta;
            uniform vec3 uRgbGain;
            uniform float uBrightness;
            uniform float uContrast;
            uniform float uVignette;
            uniform float uBloodFilter;
            uniform float uBloodStrength;
            uniform float uParallaxEnabled;
            uniform float uParallaxStrength;
            uniform float uSmoothMotion;
            uniform float uSuperResEnabled;
            uniform float uSuperResStrength;
            uniform float uDeblockStrength;
            uniform vec2 uTexelSize;
            uniform float uTimeSec;
            uniform float uAspect;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 uv = vTexSamplingCoord;
                if (uShieldEnabled > 0.5 && uMirror > 0.5) {
                    uv.x = 1.0 - uv.x;
                }

                vec2 transformedUv = uv;
                if (uShieldEnabled > 0.5 || uParallaxEnabled > 0.5) {
                    vec2 centered = uv - vec2(0.5);
                    if (uParallaxEnabled > 0.5) {
                        float radial = clamp(length(centered) * 1.414, 0.0, 1.0);
                        float depthPlane = mix(0.35, 1.0, 1.0 - radial * 0.65);
                        float breatheZoom = 1.0 + 0.025 * uParallaxStrength * sin(uTimeSec * 0.90);
                        vec2 orbit = vec2(
                            sin(uTimeSec * 1.15) * 0.014,
                            cos(uTimeSec * 0.85) * 0.009
                        ) * uParallaxStrength * depthPlane;
                        centered = (centered / breatheZoom) + orbit;
                    }
                    centered.x *= uAspect;
                    vec2 rotated = vec2(
                        centered.x * uCosTheta - centered.y * uSinTheta,
                        centered.x * uSinTheta + centered.y * uCosTheta
                    );
                    rotated.x /= max(uAspect, 0.01);
                    transformedUv = clamp((rotated / max(uZoomScale, 1.0)) + vec2(0.5), vec2(0.0), vec2(1.0));
                }

                vec4 sampleColor = texture2D(uTexSampler, transformedUv);
                vec3 graded = sampleColor.rgb;

                // AI Super-Resolution: Edge-Preserving Bilateral Deblock + Contrast-Adaptive Detail Reconstruction
                if (uSuperResEnabled > 0.5) {
                    vec2 dx = vec2(uTexelSize.x, 0.0);
                    vec2 dy = vec2(0.0, uTexelSize.y);
                    vec3 nCol = texture2D(uTexSampler, clamp(transformedUv - dy, vec2(0.0), vec2(1.0))).rgb;
                    vec3 sCol = texture2D(uTexSampler, clamp(transformedUv + dy, vec2(0.0), vec2(1.0))).rgb;
                    vec3 wCol = texture2D(uTexSampler, clamp(transformedUv - dx, vec2(0.0), vec2(1.0))).rgb;
                    vec3 eCol = texture2D(uTexSampler, clamp(transformedUv + dx, vec2(0.0), vec2(1.0))).rgb;

                    if (uDeblockStrength > 0.02) {
                        vec3 lumaVec = vec3(0.299, 0.587, 0.114);
                        float cL = dot(graded, lumaVec);
                        float wN = exp(-abs(dot(nCol, lumaVec) - cL) * 24.0);
                        float wS = exp(-abs(dot(sCol, lumaVec) - cL) * 24.0);
                        float wW = exp(-abs(dot(wCol, lumaVec) - cL) * 24.0);
                        float wE = exp(-abs(dot(eCol, lumaVec) - cL) * 24.0);
                        float wSum = 1.0 + wN + wS + wW + wE;
                        vec3 deblocked = (graded + nCol * wN + sCol * wS + wCol * wW + eCol * wE) / wSum;
                        graded = mix(graded, deblocked, clamp(uDeblockStrength * 0.72, 0.0, 0.72));
                    }

                    if (uSuperResStrength > 0.02) {
                        vec3 minNbr = min(graded, min(min(nCol, sCol), min(wCol, eCol)));
                        vec3 maxNbr = max(graded, max(max(nCol, sCol), max(wCol, eCol)));
                        vec3 localContrast = max(maxNbr - minNbr, vec3(0.02));
                        vec3 avgNbr = (nCol + sCol + wCol + eCol) * 0.25;
                        vec3 detail = graded - avgNbr;
                        // Dampen extreme high-contrast edges to avoid halo ringing while boosting soft textures
                        vec3 antiRingGain = clamp(vec3(1.0) - localContrast * 0.85, vec3(0.22), vec3(1.0));
                        graded = clamp(graded + detail * (uSuperResStrength * 1.45) * antiRingGain, minNbr * 0.94, min(maxNbr * 1.06, vec3(1.0)));
                    }
                }

                if (uSmoothMotion > 0.5) {
                    vec2 shutterDir = vec2(cos(uTimeSec * 2.1), sin(uTimeSec * 1.7)) * 0.0012;
                    vec3 trailPrev = texture2D(uTexSampler, clamp(transformedUv - shutterDir, vec2(0.0), vec2(1.0))).rgb;
                    vec3 trailNext = texture2D(uTexSampler, clamp(transformedUv + shutterDir, vec2(0.0), vec2(1.0))).rgb;
                    vec3 softFlow = (trailPrev + trailNext) * 0.5;
                    graded = clamp(graded * 1.08 - softFlow * 0.08 + (softFlow - graded) * 0.14, vec3(0.0), vec3(1.0));
                }

                if (uShieldEnabled > 0.5) {
                    graded = (graded - vec3(0.5)) * uContrast + vec3(0.5) + vec3(uBrightness);
                    graded *= uRgbGain;
                    if (uVignette > 0.005) {
                        float dist = length((vTexSamplingCoord - vec2(0.5)) * vec2(1.414));
                        float vigFactor = 1.0 - smoothstep(0.45, 1.05, dist) * uVignette;
                        graded *= vigFactor;
                    }
                }

                if (uBloodFilter > 0.5 && uBloodStrength > 0.01) {
                    float redDom = clamp((graded.r - max(graded.g, graded.b)) * 2.8, 0.0, 1.0);
                    float lum = dot(graded, vec3(0.299, 0.587, 0.114));
                    vec3 cooled = vec3(lum * 0.88, lum * 0.86, lum * 0.85);
                    graded = mix(graded, cooled, redDom * uBloodStrength);
                }

                gl_FragColor = vec4(clamp(graded, vec3(0.0), vec3(1.0)), sampleColor.a);
            }
        """
    }
}
