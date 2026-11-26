package com.example

import com.example.data.HardsubMaskEngine
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HardsubMaskEngineTest {

    @Test
    fun `computeNormalizedRect centers box within frame and clamps out-of-bounds centers`() {
        val offscreen = HardsubMaskConfig(
            enabled = true,
            centerXFraction = 0.02f,
            centerYFraction = 0.99f,
            widthFraction = 0.80f,
            heightFraction = 0.20f,
        )
        val rect = HardsubMaskEngine.computeNormalizedRect(offscreen)
        assertEquals(0.0f, rect.left, 0.001f)
        assertEquals(0.80f, rect.right, 0.001f)
        assertEquals(1.0f, rect.bottom, 0.001f)
        assertEquals(0.80f, rect.top, 0.001f)
    }

    @Test
    fun `computeGlUvRect flips top-down Y axis cleanly into bottom-left UV space`() {
        val config = HardsubMaskConfig(
            enabled = true,
            centerXFraction = 0.50f,
            centerYFraction = 0.85f,
            widthFraction = 0.80f,
            heightFraction = 0.10f,
        )
        val uv = HardsubMaskEngine.computeGlUvRect(config)
        // top = 0.80 -> uvTop = 0.20; bottom = 0.90 -> uvBottom = 0.10
        assertEquals(0.10f, uv[0], 0.001f)
        assertEquals(0.10f, uv[1], 0.001f)
        assertEquals(0.90f, uv[2], 0.001f)
        assertEquals(0.20f, uv[3], 0.001f)
    }

    @Test
    fun `computeNdcCenter maps bottom subtitle bar into negative NDC Y`() {
        val bottomBar = HardsubMaskConfig(
            enabled = true,
            centerXFraction = 0.50f,
            centerYFraction = 0.85f,
            widthFraction = 0.88f,
            heightFraction = 0.14f,
        )
        val (ndcX, ndcY) = HardsubMaskEngine.computeNdcCenter(bottomBar)
        assertEquals(0f, ndcX, 0.01f)
        assertEquals(-0.70f, ndcY, 0.01f)
    }

    @Test
    fun `applyDragDelta moves box smoothly without leaving video bounds`() {
        val base = HardsubMaskConfig(
            enabled = true,
            mode = HardsubMaskMode.BLUR_MASK,
            centerXFraction = 0.50f,
            centerYFraction = 0.50f,
            widthFraction = 0.60f,
            heightFraction = 0.20f,
        )
        val draggedUp = HardsubMaskEngine.applyDragDelta(base, dxFraction = 0.10f, dyFraction = -0.20f)
        assertEquals(0.60f, draggedUp.centerXFraction, 0.001f)
        assertEquals(0.30f, draggedUp.centerYFraction, 0.001f)

        val draggedTooFar = HardsubMaskEngine.applyDragDelta(base, dxFraction = 2.0f, dyFraction = 2.0f)
        val rect = HardsubMaskEngine.computeNormalizedRect(draggedTooFar)
        assertTrue(rect.right <= 1.0001f)
        assertTrue(rect.bottom <= 1.0001f)
    }

    @Test
    fun `applyPreset enables mask and applies preset dimensions`() {
        val topPreset = HardsubMaskEngine.PRESETS.first { it.id == "top_banner" }
        val updated = HardsubMaskEngine.applyPreset(HardsubMaskConfig(enabled = false), topPreset)
        assertTrue(updated.enabled)
        assertEquals(topPreset.centerY, updated.centerYFraction, 0.001f)
        assertEquals(topPreset.width, updated.widthFraction, 0.001f)
        assertEquals(topPreset.height, updated.heightFraction, 0.001f)
    }
}
