package com.yuruan.neuqassist.ui.theme

import androidx.compose.ui.graphics.Color
import com.yuruan.neuqassist.data.DateUtil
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

        val (lTopMid, lBotMid) = computeBackdropOverlayAlphas(bgEnabled = true, bgDim = 0.78f, isDark = false)
        assertTrue("light mid top=$lTopMid", lTopMid in 0.44f..0.48f)
        assertTrue("light mid bot=$lBotMid", lBotMid in 0.77f..0.79f)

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

        // Light normal & ongoing course card text vs background >= 4.5:1
        val lightPanelBase = Color(0xFFF5F3F8)
        CourseColorsLight.forEachIndexed { idx, spec ->
            val blendedBg = compositeOver(spec.bg, lightPanelBase)
            val normalRatio = contrastRatio(spec.text, blendedBg)
            val ongoingRatio = contrastRatio(spec.text, spec.ongoingBg)
            assertTrue("light course[$idx] normal contrast=$normalRatio", normalRatio >= 4.5)
            assertTrue("light course[$idx] ongoing contrast=$ongoingRatio", ongoingRatio >= 4.5)
        }

        // Dark normal & ongoing course card text vs background >= 4.5:1
        val darkPanelBase = Color(0xFF1B1D27)
        CourseColorsDark.forEachIndexed { idx, spec ->
            val blendedBg = compositeOver(spec.bg, darkPanelBase)
            val normalRatio = contrastRatio(spec.text, blendedBg)
            val ongoingRatio = contrastRatio(spec.text, spec.ongoingBg)
            assertTrue("dark course[$idx] normal contrast=$normalRatio", normalRatio >= 4.5)
            assertTrue("dark course[$idx] ongoing contrast=$ongoingRatio", ongoingRatio >= 4.5)
        }

        // Apple Liquid Glass tokens & pill selected contrast
        assertEquals(Color(0xFF0071E3), PrimaryBlue)
        assertEquals(Color(0xFFF5F5F7), LightAppColors.pageFallback)
        assertTrue(contrastRatio(LightAppColors.pillSelectedFg, LightAppColors.pillSelectedBg) >= 12.0)
        assertTrue(contrastRatio(DarkAppColors.pillSelectedFg, DarkAppColors.pillSelectedBg) >= 12.0)

        // Wallpaper immersive mode tokens alignment
        assertTrue(LightAppColors.wpSchedPanelBg.alpha in 0.64f..0.68f)
        assertTrue(LightAppColors.wpUnifiedPanelBg.alpha in 0.75f..0.79f)
        assertTrue(LightAppColors.wpDockTint.alpha in 0.60f..0.64f)
        assertTrue(LightAppColors.solidPastBg.alpha in 0.70f..0.74f)
        assertEquals(Color(0xFF0058C0), LightAppColors.wpActionLink)
        assertTrue(DarkAppColors.wpUnifiedPanelBg.alpha > 0.7f)
        assertTrue(contrastRatio(LightAppColors.wpActionLink, Color(0xFFF5F5F7)) >= 4.5)
    }

    @Test
    fun dateUtilDayPillPartsFormats5DaysCleanly() {
        val (top0, bot0) = DateUtil.dayPillParts(0)
        val (top1, bot1) = DateUtil.dayPillParts(1)
        val (top2, bot2) = DateUtil.dayPillParts(2)
        assertEquals("今天", top0)
        assertEquals("明天", top1)
        assertTrue(top2.startsWith("周"))
        val slashDate = Regex("^\\d{1,2}/\\d{1,2}$")
        assertTrue(slashDate.matches(bot0))
        assertTrue(slashDate.matches(bot1))
        assertTrue(slashDate.matches(bot2))
    }

    @Test
    fun desaturateColorPreservesAlphaAndReducesChroma() {
        val src = Color(0xCCEF5E38)
        assertEquals(src, desaturateColor(src, 1.0f))

        val gray = desaturateColor(src, 0.0f)
        assertEquals(src.alpha, gray.alpha, 0.001f)
        assertEquals(gray.red, gray.green, 0.001f)
        assertEquals(gray.green, gray.blue, 0.001f)

        val muted = desaturateColor(src, 0.24f)
        assertEquals(src.alpha, muted.alpha, 0.001f)
        val origSpread = src.red - src.blue
        val mutedSpread = muted.red - muted.blue
        assertTrue(mutedSpread > 0f && mutedSpread < origSpread * 0.30f)
    }

    private fun compositeOver(fg: Color, bg: Color): Color {
        val a = fg.alpha
        return Color(
            red = fg.red * a + bg.red * (1f - a),
            green = fg.green * a + bg.green * (1f - a),
            blue = fg.blue * a + bg.blue * (1f - a),
            alpha = 1f
        )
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
