package com.yuruan.neuqassist.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTokensAndThemeTest {

    @Test
    fun darkAndLightCoursePalettesAlignAndWrapSafely() {
        assertEquals(8, CourseColorsLight.size)
        assertEquals(8, CourseColorsDark.size)
        for (i in 0 until 8) {
            assertEquals(
                "solid color must stay identical for preview/edit dot at index $i",
                CourseColorsLight[i].solid,
                CourseColorsDark[i].solid
            )
            assertEquals(CourseColorsLight[i], courseColorSpecAt(i, darkTheme = false))
            assertEquals(CourseColorsDark[i], courseColorSpecAt(i, darkTheme = true))
            assertNotEquals(Color.Unspecified, CourseColorsLight[i].ongoingBg)
            assertNotEquals(Color.Unspecified, CourseColorsDark[i].ongoingBg)
        }
        assertEquals(CourseColorsDark[0], courseColorSpecAt(8, darkTheme = true))
        assertEquals(CourseColorsDark[7], courseColorSpecAt(-1, darkTheme = true))
        assertEquals(CourseColorsLight[7], courseColorSpecAt(-1, darkTheme = false))
    }

    @Test
    fun backdropOverlayAlphasMatchLightAndDarkRanges() {
        assertEquals(1f to 1f, computeBackdropOverlayAlphas(bgEnabled = false, bgDim = 0.6f, isDark = false))
        assertEquals(1f to 1f, computeBackdropOverlayAlphas(bgEnabled = false, bgDim = 0.8f, isDark = true))

        val (lTopMin, lBotMin) = computeBackdropOverlayAlphas(bgEnabled = true, bgDim = 0.6f, isDark = false)
        assertEquals(0.32f, lTopMin, 0.001f)
        assertEquals(0.60f, lBotMin, 0.001f)

        val (dTopMin, dBotMin) = computeBackdropOverlayAlphas(bgEnabled = true, bgDim = 0.6f, isDark = true)
        assertEquals(0.48f, dTopMin, 0.001f)
        assertEquals(0.74f, dBotMin, 0.001f)
        assertTrue(dTopMin > lTopMin && dBotMin > lBotMin)

        val (dTopMid, dBotMid) = computeBackdropOverlayAlphas(bgEnabled = true, bgDim = 0.78f, isDark = true)
        assertTrue(dTopMid in 0.50f..0.70f)
        assertTrue(dBotMid in 0.80f..0.92f)

        val (dTopMax, dBotMax) = computeBackdropOverlayAlphas(bgEnabled = true, bgDim = 1.0f, isDark = true)
        assertEquals(1f, dTopMax, 0.001f)
        assertEquals(1f, dBotMax, 0.001f)
    }

    @Test
    fun liquidGlassFresnelGainIsAttenuatedInDarkMode() {
        assertEquals(0.08f, glassFresnelGain(isDark = false), 0.0001f)
        assertEquals(0.04f, glassFresnelGain(isDark = true), 0.0001f)
    }

    @Test
    fun semanticLightAndDarkColorsHaveAccessibleContrast() {
        assertFalse(LightAppColors.isDark)
        assertTrue(DarkAppColors.isDark)

        assertTrue(contrastRatio(LightAppColors.textPrimary, LightAppColors.sheetBg) >= 12.0)
        assertTrue(contrastRatio(DarkAppColors.textPrimary, DarkAppColors.sheetBg) >= 12.0)

        assertTrue(contrastRatio(LightAppColors.textSecondary, LightAppColors.sheetBg) >= 4.5)
        assertTrue(contrastRatio(DarkAppColors.textSecondary, DarkAppColors.sheetBg) >= 4.5)

        // Dark ongoing course card text vs opaque ongoing card background >= 4.5:1
        CourseColorsDark.forEachIndexed { idx, spec ->
            val ratio = contrastRatio(spec.text, spec.ongoingBg)
            assertTrue("dark course[$idx] ongoing contrast=$ratio", ratio >= 4.5)
        }
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = luminance(fg)
        val l2 = luminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun ch(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }
}
