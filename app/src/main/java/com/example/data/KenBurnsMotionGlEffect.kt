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
import com.example.model.KenBurnsMotionConfig

/**
 * OpenGL ES 2.0 Media3 composition effect driving continuous Ken Burns zoom/pan drift and
 * beat-locked Punch-Zoom bursts via monotonic presentation timestamps.
 *
 * Placed before Burmese subtitles, hardsub masks, and watermarks so text overlays stay razor-sharp.
 */
@OptIn(UnstableApi::class)
class KenBurnsMotionGlEffect(
    private val config: KenBurnsMotionConfig,
    private val beatPeakTimesMs: List<Long>,
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !config.enabled
    }

    @Throws(VideoFrameProcessingException::class)
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return KenBurnsMotionShaderProgram(
            useHdr = useHdr,
            config = config,
            beatPeakTimesMs = beatPeakTimesMs,
        )
    }
}

@OptIn(UnstableApi::class)
private class KenBurnsMotionShaderProgram(
    useHdr: Boolean,
    private val config: KenBurnsMotionConfig,
    private val beatPeakTimesMs: List<Long>,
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
        val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
        val transform = KenBurnsMotionEngine.evaluateMotionAt(
            timeMs = timeMs,
            config = config,
            beatPeakTimesMs = beatPeakTimesMs,
        )
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uScale", transform.scale)
            program.setFloatsUniform(
                "uPan",
                floatArrayOf(transform.panXNormalized, transform.panYNormalized),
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
            uniform float uScale;
            uniform vec2 uPan;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec2 centered = (vTexSamplingCoord - vec2(0.5)) / max(uScale, 1.0);
                vec2 uv = clamp(centered + vec2(0.5) + uPan, vec2(0.0), vec2(1.0));
                gl_FragColor = texture2D(uTexSampler, uv);
            }
        """
    }
}
