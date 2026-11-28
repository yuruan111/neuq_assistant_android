package com.yuruan.neuqassist.ui

import com.yuruan.neuqassist.ui.theme.CourseColors
import com.yuruan.neuqassist.ui.theme.CourseColorsDark
import com.yuruan.neuqassist.ui.theme.CourseColorsLight
import com.yuruan.neuqassist.ui.theme.CoursePalette
import com.yuruan.neuqassist.ui.theme.courseColorSpecAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassAndBlurTest {

    @Test
    fun resolvesLiquidGlassTierBySdkAndShaderSupport() {
        assertEquals(LiquidGlassTier.AGSL_REFRACTION, resolveLiquidGlassTier(34, shaderSupported = true))
        assertEquals(LiquidGlassTier.AGSL_REFRACTION, resolveLiquidGlassTier(33, shaderSupported = true))
        assertEquals(LiquidGlassTier.BLUR_ONLY, resolveLiquidGlassTier(33, shaderSupported = false))
        assertEquals(LiquidGlassTier.BLUR_ONLY, resolveLiquidGlassTier(32, shaderSupported = true))
        assertEquals(LiquidGlassTier.BLUR_ONLY, resolveLiquidGlassTier(31, shaderSupported = false))
        assertEquals(LiquidGlassTier.SPECULAR_FALLBACK, resolveLiquidGlassTier(30, shaderSupported = true))
        assertEquals(LiquidGlassTier.SPECULAR_FALLBACK, resolveLiquidGlassTier(24, shaderSupported = true))
    }

    @Test
    fun boxBlurRejectsInvalidDimensionsAndParameters() {
        val buf = IntArray(16) { 0xFFFFFFFF.toInt() }
        assertFalse(boxBlurPixels(buf, width = 0, height = 4, radius = 2, passes = 1))
        assertFalse(boxBlurPixels(buf, width = 4, height = 0, radius = 2, passes = 1))
        assertFalse(boxBlurPixels(buf, width = -2, height = 4, radius = 2, passes = 1))
        assertFalse(boxBlurPixels(buf, width = 4, height = 4, radius = 0, passes = 1))
        assertFalse(boxBlurPixels(buf, width = 4, height = 4, radius = 2, passes = 0))
        assertFalse(boxBlurPixels(buf, width = 5, height = 4, radius = 1, passes = 1)) // 5*4 > 16
        assertFalse(boxBlurPixels(buf, width = Int.MAX_VALUE, height = 2, radius = 1, passes = 1))
    }

    @Test
    fun boxBlurPreservesSolidColorAndDiffusesImpulse() {
        val solidColor = 0xFF4A7BD0.toInt()
        val solid = IntArray(25) { solidColor }
        assertTrue(boxBlurPixels(solid, width = 5, height = 5, radius = 1, passes = 3))
        for (px in solid) {
            assertEquals(solidColor, px)
        }

        val impulse = IntArray(25) { 0xFF000000.toInt() }
        impulse[12] = 0xFFFFFFFF.toInt() // center (2,2)
        assertTrue(boxBlurPixels(impulse, width = 5, height = 5, radius = 1, passes = 2))
        val centerAfter = impulse[12] and 0xFF
        val neighborAfter = impulse[11] and 0xFF
        assertTrue("center pixel should dim after blur, got $centerAfter", centerAfter in 1..254)
        assertTrue("neighbor pixel should brighten after blur, got $neighborAfter", neighborAfter > 0)
    }

    @Test
    fun mapsCourseColorSpecsSafelyForAllIndices() {
        assertEquals(8, CourseColors.size)
        assertEquals(CourseColorsLight, CourseColors)
        assertEquals(8, CourseColorsDark.size)
        assertEquals(CourseColors.map { it.solid }, CoursePalette)
        assertEquals(CourseColors[0], courseColorSpecAt(0))
        assertEquals(CourseColors[7], courseColorSpecAt(7))
        assertEquals(CourseColors[0], courseColorSpecAt(8))
        assertEquals(CourseColors[7], courseColorSpecAt(-1))
        assertEquals(CourseColors[5], courseColorSpecAt(-3))
        assertEquals(CourseColorsDark[0], courseColorSpecAt(8, darkTheme = true))
        assertEquals(CourseColorsDark[7], courseColorSpecAt(-1, darkTheme = true))
    }
}
