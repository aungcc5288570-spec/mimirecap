package com.example

import com.example.data.CanvasLayoutMath
import com.example.model.CanvasAspectRatio
import com.example.model.CropSpec
import com.example.model.VideoScaleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasAspectRatioTest {

    @Test
    fun `rotation 90 and 270 swap display dimensions while 0 and 180 preserve them`() {
        assertEquals(1080 to 1920, CanvasLayoutMath.computeDisplayDimensions(1920, 1080, 90))
        assertEquals(1080 to 1920, CanvasLayoutMath.computeDisplayDimensions(1920, 1080, 270))
        assertEquals(1920 to 1080, CanvasLayoutMath.computeDisplayDimensions(1920, 1080, 0))
        assertEquals(1920 to 1080, CanvasLayoutMath.computeDisplayDimensions(1920, 1080, 180))
    }

    @Test
    fun `export dimensions match 720p and 1080p aspect ratios accurately`() {
        val portraitFhd = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_9_16, 1920, 1080)
        assertEquals(1080, portraitFhd.width)
        assertEquals(1920, portraitFhd.height)

        val portraitHd = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_9_16, 1280, 720)
        assertEquals(720, portraitHd.width)
        assertEquals(1280, portraitHd.height)

        val landscapeFhd = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_16_9, 1080, 1920)
        assertEquals(1920, landscapeFhd.width)
        assertEquals(1080, landscapeFhd.height)

        val landscapeHd = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_16_9, 720, 1280)
        assertEquals(1280, landscapeHd.width)
        assertEquals(720, landscapeHd.height)

        val squareFhd = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_1_1, 1920, 1080)
        assertEquals(1080, squareFhd.width)
        assertEquals(1080, squareFhd.height)

        val originalPortrait = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.ORIGINAL, 1080, 1920)
        assertEquals(1080, originalPortrait.width)
        assertEquals(1920, originalPortrait.height)
    }

    @Test
    fun `FIT mode preserves exact portrait video aspect inside 16_9 canvas with pillarbox bounds`() {
        val layout = CanvasLayoutMath.computeNormalizedLayout(
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetWidth = 1920,
            targetHeight = 1080,
            scaleMode = VideoScaleMode.FIT,
            cropSpec = CropSpec(),
        )
        // Destination box should span full height (0..1) and centered width fraction = (9/16)/(16/9) = 0.3164
        assertEquals(0f, layout.dstTop, 0.001f)
        assertEquals(1f, layout.dstBottom, 0.001f)
        assertEquals(0.3164f, layout.dstWidthFraction, 0.002f)

        // Resulting pixel rect on 1920x1080 canvas must have exact 9:16 visual ratio (0.5625)
        val renderedPixelAspect = (1920f * layout.dstWidthFraction) / (1080f * layout.dstHeightFraction)
        assertEquals(9f / 16f, renderedPixelAspect, 0.002f)

        // Blurred backdrop cover window must also match 16:9 pixel ratio in source space
        val bgSamplePixelAspect = (1080f * (layout.bgCoverRight - layout.bgCoverLeft)) /
            (1920f * (layout.bgCoverBottom - layout.bgCoverTop))
        assertEquals(16f / 9f, bgSamplePixelAspect, 0.01f)
    }

    @Test
    fun `CROP mode preserves 1_1 pixel proportion when filling 16_9 canvas from portrait source`() {
        val layout = CanvasLayoutMath.computeNormalizedLayout(
            sourceWidth = 1080,
            sourceHeight = 1920,
            targetWidth = 1920,
            targetHeight = 1080,
            scaleMode = VideoScaleMode.CROP,
            cropSpec = CropSpec(),
        )
        assertEquals(0f, layout.dstLeft, 0.001f)
        assertEquals(1f, layout.dstRight, 0.001f)
        assertEquals(0f, layout.dstTop, 0.001f)
        assertEquals(1f, layout.dstBottom, 0.001f)

        // Sampled source region pixel aspect must equal target canvas aspect (16:9), never stretched
        val sampledPixelAspect = (1080f * (layout.fgSrcRight - layout.fgSrcLeft)) /
            (1920f * (layout.fgSrcBottom - layout.fgSrcTop))
        assertEquals(16f / 9f, sampledPixelAspect, 0.01f)
    }

    @Test
    fun `OpenGL UV flip maps top-down crop coordinates cleanly into bottom-left texture space`() {
        val layout = CanvasLayoutMath.computeNormalizedLayout(
            sourceWidth = 1920,
            sourceHeight = 1080,
            targetWidth = 1080,
            targetHeight = 1920,
            scaleMode = VideoScaleMode.FIT,
            cropSpec = CropSpec(),
        )
        val glDst = layout.toGlDstVec4()
        assertEquals(0f, glDst[0], 0.001f)
        assertEquals(1f, glDst[2], 0.001f)
        assertTrue(glDst[1] > 0.3f)
        assertTrue(glDst[3] < 0.7f)
        assertEquals(0.3164f, glDst[3] - glDst[1], 0.002f)
    }
}
