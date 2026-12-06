package com.yuruan.neuqassist.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * 全局语义配色系统 —— 对齐 HarmonyOS 端 base/color.json + dark/color.json、ScheduleTheme.ets 与 mockup.html。
 *
 * 所有页面统一从 LocalAppColors.current 与 MaterialTheme.colorScheme 读取颜色，
 * 严禁在业务页面分散硬编码浅色静态色。
 */

/** 默认品牌主色（Apple 强调蓝） */
val PrimaryBlue = Color(0xFF0071E3)

@Immutable
data class AppColors(
    val isDark: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textQuaternary: Color,
    val textOnAccent: Color,
    val surfaceGlass: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val sheetBg: Color,
    val pageFallback: Color,
    val btnGlass: Color,
    val toastBg: Color,
    val scrim: Color,
    val borderGlass: Color,
    val lineSubtle: Color,
    val lineStrong: Color,
    val hairline: Color,
    val trackMuted: Color,
    val tileBg: Color,
    val pillSelectedBg: Color,
    val pillSelectedFg: Color,
    val heroGradStart: Color,
    val heroGradEnd: Color,
    val heroOrbLight: Color,
    val heroOrbAccent: Color,
    val liveDot: Color,
    val shadowPanel: Color,
    val glassTint: Color,
    val glassButtonTint: Color,
    val glassFallback: Color,
    val glassTopHighlight: Color,
    val glassBorderTL: Color,
    val glassBorderMid: Color,
    val glassBorderBR: Color,
    val glassShadow: Color,
    val dockIndicatorHighlight: Color,
    val dockIndicatorBorderTop: Color,
    val overlayTop: Color,
    val overlayBottom: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val info: Color,
    val infoBg: Color,
    val campusSouthBg: Color,
    val campusSouthText: Color,
    val campusMainBg: Color,
    val campusMainText: Color,
    val badgeRest: Color,
    val badgeWork: Color,
    val gridDashNormal: Color,
    val gridDashSolid: Color,
    val pastBg: Color,
    val pastBar: Color,
    val pastText: Color,
    val foldPillBg: Color,
    val breakLine: Color,
    val wpSchedPanelBg: Color,
    val wpSchedHeaderBg: Color,
    val wpSchedHeaderDivider: Color,
    val wpUnifiedPanelBg: Color,
    val wpPanelBorder: Color,
    val wpPanelTopHighlight: Color,
    val wpTileBg: Color,
    val wpSegTrackBg: Color,
    val wpSegActiveBg: Color,
    val wpDockTint: Color,
    val wpCompactNavTint: Color,
    val wpChromeTextSecondary: Color,
    val wpChromeTextLabel: Color,
    val wpWeekBadgeBg: Color,
    val wpWeekBadgeBorder: Color,
    val wpGridLineNormal: Color,
    val wpGridColDivider: Color,
    val solidPastBg: Color,
    val solidCardTopHighlight: Color,
    val wpActionLink: Color
)

val LightAppColors = AppColors(
    isDark = false,
    textPrimary = Color(0xFF1D1D1F),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFF86868B),
    textQuaternary = Color(0xFFAEAEB2),
    textOnAccent = Color(0xFFFFFFFF),
    surfaceGlass = Color(0xCCFFFFFF),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0x0D000000),
    sheetBg = Color(0xFFFFFFFF),
    pageFallback = Color(0xFFF5F5F7),
    btnGlass = Color(0xC7FFFFFF),
    toastBg = Color(0xE01D1D1F),
    scrim = Color(0x47000000),
    borderGlass = Color(0xEBFFFFFF),
    lineSubtle = Color(0x12000000),
    lineStrong = Color(0x21000000),
    hairline = Color(0x12000000),
    trackMuted = Color(0xFFE8E8ED),
    tileBg = Color(0xFFF5F5F7),
    pillSelectedBg = Color(0xFF1D1D1F),
    pillSelectedFg = Color(0xFFFFFFFF),
    heroGradStart = Color(0xFF0071E3),
    heroGradEnd = Color(0xFF5E5CE6),
    heroOrbLight = Color(0x38FFFFFF),
    heroOrbAccent = Color(0x857850FF),
    liveDot = Color(0xFF30D158),
    shadowPanel = Color(0x14000000),
    glassTint = Color(0xBDFFFFFF),
    glassButtonTint = Color(0xC7FFFFFF),
    glassFallback = Color(0xEBFFFFFF),
    glassTopHighlight = Color(0x8CFFFFFF),
    glassBorderTL = Color(0xF0FFFFFF),
    glassBorderMid = Color(0x4DFFFFFF),
    glassBorderBR = Color(0xB8FFFFFF),
    glassShadow = Color(0x1C000000),
    dockIndicatorHighlight = Color(0x99FFFFFF),
    dockIndicatorBorderTop = Color(0xADFFFFFF),
    overlayTop = Color(0xFFF5F5F7),
    overlayBottom = Color(0xFFF5F5F7),
    success = Color(0xFF248A3D),
    successBg = Color(0x1F248A3D),
    warning = Color(0xFFD98218),
    warningBg = Color(0x1FD98218),
    danger = Color(0xFFFF3B30),
    dangerBg = Color(0x1FFF3B30),
    info = Color(0xFF0071E3),
    infoBg = Color(0x1A0071E3),
    campusSouthBg = Color(0x0D000000),
    campusSouthText = Color(0xFF6E6E73),
    campusMainBg = Color(0x0D000000),
    campusMainText = Color(0xFF6E6E73),
    badgeRest = Color(0xFFFF3B30),
    badgeWork = Color(0xFF5E5CE6),
    gridDashNormal = Color(0x0D000000),
    gridDashSolid = Color(0x1A000000),
    pastBg = Color(0xFFF2F2F5),
    pastBar = Color(0xFFC7C7CC),
    pastText = Color(0xFF86868B),
    foldPillBg = Color(0xFFF5F5F7),
    breakLine = Color(0x12000000),
    wpSchedPanelBg = Color(0xA8FFFFFF),
    wpSchedHeaderBg = Color(0x57FFFFFF),
    wpSchedHeaderDivider = Color(0x14000000),
    wpUnifiedPanelBg = Color(0xC4FFFFFF),
    wpPanelBorder = Color(0xD1FFFFFF),
    wpPanelTopHighlight = Color(0xEBFFFFFF),
    wpTileBg = Color(0x0E000000),
    wpSegTrackBg = Color(0x11000000),
    wpSegActiveBg = Color(0xEBFFFFFF),
    wpDockTint = Color(0x9EFFFFFF),
    wpCompactNavTint = Color(0xA8FFFFFF),
    wpChromeTextSecondary = Color(0xC71D1D1F),
    wpChromeTextLabel = Color(0xBD1D1D1F),
    wpWeekBadgeBg = Color(0xBDFFFFFF),
    wpWeekBadgeBorder = Color(0xE0FFFFFF),
    wpGridLineNormal = Color(0x17000000),
    wpGridColDivider = Color(0x0E000000),
    solidPastBg = Color(0xB88E94A2),
    solidCardTopHighlight = Color(0x47FFFFFF),
    wpActionLink = Color(0xFF0058C0)
)

val DarkAppColors = AppColors(
    isDark = true,
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA1A1A6),
    textTertiary = Color(0xFF86868B),
    textQuaternary = Color(0xFF5A5D6A),
    textOnAccent = Color(0xFFFFFFFF),
    surfaceGlass = Color(0xBA1C1E28),
    surfaceCard = Color(0xFF1C1E28),
    surfaceSubtle = Color(0x14FFFFFF),
    sheetBg = Color(0xFF1C1E28),
    pageFallback = Color(0xFF12131A),
    btnGlass = Color(0x26FFFFFF),
    toastBg = Color(0xEB2C3042),
    scrim = Color(0x99000000),
    borderGlass = Color(0x1FFFFFFF),
    lineSubtle = Color(0x1AFFFFFF),
    lineStrong = Color(0x2BFFFFFF),
    hairline = Color(0x1AFFFFFF),
    trackMuted = Color(0xFF2C2E3A),
    tileBg = Color(0xFF242632),
    pillSelectedBg = Color(0xFFF5F5F7),
    pillSelectedFg = Color(0xFF1D1D1F),
    heroGradStart = Color(0xFF0A84FF),
    heroGradEnd = Color(0xFF5E5CE6),
    heroOrbLight = Color(0x29FFFFFF),
    heroOrbAccent = Color(0x667850FF),
    liveDot = Color(0xFF30D158),
    shadowPanel = Color(0x40000000),
    glassTint = Color(0x471C1E28),
    glassButtonTint = Color(0x59232634),
    glassFallback = Color(0xD61E202C),
    glassTopHighlight = Color(0x24FFFFFF),
    glassBorderTL = Color(0x3DFFFFFF),
    glassBorderMid = Color(0x14FFFFFF),
    glassBorderBR = Color(0x24FFFFFF),
    glassShadow = Color(0x4D000000),
    dockIndicatorHighlight = Color(0x1FFFFFFF),
    dockIndicatorBorderTop = Color(0x33FFFFFF),
    overlayTop = Color(0xFF12131A),
    overlayBottom = Color(0xFF12131A),
    success = Color(0xFF30D158),
    successBg = Color(0x3330D158),
    warning = Color(0xFFFF9F0A),
    warningBg = Color(0x33FF9F0A),
    danger = Color(0xFFFF453A),
    dangerBg = Color(0x33FF453A),
    info = Color(0xFF0A84FF),
    infoBg = Color(0x330A84FF),
    campusSouthBg = Color(0x14FFFFFF),
    campusSouthText = Color(0xFFA1A1A6),
    campusMainBg = Color(0x14FFFFFF),
    campusMainText = Color(0xFFA1A1A6),
    badgeRest = Color(0xFFFF6961),
    badgeWork = Color(0xFF7D7AFF),
    gridDashNormal = Color(0x12FFFFFF),
    gridDashSolid = Color(0x24FFFFFF),
    pastBg = Color(0xFF232532),
    pastBar = Color(0xFF5A6072),
    pastText = Color(0xFF868A9B),
    foldPillBg = Color(0xFF242632),
    breakLine = Color(0x1AFFFFFF),
    wpSchedPanelBg = Color(0xAD1C1E28),
    wpSchedHeaderBg = Color(0x571C1E28),
    wpSchedHeaderDivider = Color(0x24FFFFFF),
    wpUnifiedPanelBg = Color(0xC41C1E28),
    wpPanelBorder = Color(0x2EFFFFFF),
    wpPanelTopHighlight = Color(0x29FFFFFF),
    wpTileBg = Color(0x14FFFFFF),
    wpSegTrackBg = Color(0x1AFFFFFF),
    wpSegActiveBg = Color(0xE02A2D3C),
    wpDockTint = Color(0x521C1E28),
    wpCompactNavTint = Color(0xA81C1E28),
    wpChromeTextSecondary = Color(0xD9F5F5F7),
    wpChromeTextLabel = Color(0xCCF5F5F7),
    wpWeekBadgeBg = Color(0x731C1E28),
    wpWeekBadgeBorder = Color(0x33FFFFFF),
    wpGridLineNormal = Color(0x21FFFFFF),
    wpGridColDivider = Color(0x1AFFFFFF),
    solidPastBg = Color(0xB84A505E),
    solidCardTopHighlight = Color(0x38FFFFFF),
    wpActionLink = Color(0xFF64A9FF)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
val LocalWallpaperActive = staticCompositionLocalOf { false }

/**
 * 课程配色规格：
 *  - bar：左侧色条与进行中边框
 *  - bg：柔和背景
 *  - text：文字前景色
 *  - solid：经典实底
 *  - ongoingBg：进行中实心柔和底（避免卡片重叠背景发灰）
 */
data class CourseColorSpec(
    val bar: Color,
    val bg: Color,
    val text: Color,
    val solid: Color,
    val ongoingBg: Color
)

/**
 * 8 组浅色课程配色（下标 0..7 与既有 CoursePalette 一一对应，无需迁移旧数据）：
 *  0 珊瑚橙 / 1 柔粉 / 2 青碧 / 3 晴蓝 / 4 柔紫 / 5 琥珀 / 6 青绿 / 7 浅绯
 */
val CourseColorsLight: List<CourseColorSpec> = listOf(
    CourseColorSpec(bar = Color(0xFFD96B27), bg = Color(0xFFFDF2EC), text = Color(0xFF6B2D08), solid = Color(0xFFF09A3E), ongoingBg = Color(0xFFFBE5D8)),
    CourseColorSpec(bar = Color(0xFFC94A6A), bg = Color(0xFFFBF0F3), text = Color(0xFF692034), solid = Color(0xFFEE6E9F), ongoingBg = Color(0xFFF6DCE3)),
    CourseColorSpec(bar = Color(0xFF1A939C), bg = Color(0xFFECF7F8), text = Color(0xFF10494F), solid = Color(0xFF3FB39B), ongoingBg = Color(0xFFD6EFF1)),
    CourseColorSpec(bar = Color(0xFF0071E3), bg = Color(0xFFEEF5FD), text = Color(0xFF103A68), solid = Color(0xFF5B9BE0), ongoingBg = Color(0xFFDCEBFC)),
    CourseColorSpec(bar = Color(0xFF5E5CE6), bg = Color(0xFFF1F1FC), text = Color(0xFF2B2978), solid = Color(0xFF9B7FDF), ongoingBg = Color(0xFFE2E2FA)),
    CourseColorSpec(bar = Color(0xFFD98218), bg = Color(0xFFFDF5E9), text = Color(0xFF663D08), solid = Color(0xFFD9A83F), ongoingBg = Color(0xFFFAE8CE)),
    CourseColorSpec(bar = Color(0xFF28A768), bg = Color(0xFFEDF8F2), text = Color(0xFF144D32), solid = Color(0xFF68BE7D), ongoingBg = Color(0xFFD8F0E4)),
    CourseColorSpec(bar = Color(0xFFC94040), bg = Color(0xFFFCF0F0), text = Color(0xFF6E1C1C), solid = Color(0xFFE57373), ongoingBg = Color(0xFFF7DADA))
)

/** 8 组深色课程配色（提升未上/未来周彩度，保留高对比浅亮文字与深色进行中实底） */
val CourseColorsDark: List<CourseColorSpec> = listOf(
    CourseColorSpec(bar = Color(0xFFF78363), bg = Color(0x57F78363), text = Color(0xFFFBD1C4), solid = Color(0xFFF09A3E), ongoingBg = Color(0xFF542E25)),
    CourseColorSpec(bar = Color(0xFFF279AB), bg = Color(0x57F279AB), text = Color(0xFFFCCDE1), solid = Color(0xFFEE6E9F), ongoingBg = Color(0xFF52283E)),
    CourseColorSpec(bar = Color(0xFF3BC9B9), bg = Color(0x543BC9B9), text = Color(0xFFBCF2E8), solid = Color(0xFF3FB39B), ongoingBg = Color(0xFF1F4C46)),
    CourseColorSpec(bar = Color(0xFF6498F0), bg = Color(0x546498F0), text = Color(0xFFC8DCFA), solid = Color(0xFF5B9BE0), ongoingBg = Color(0xFF263E63)),
    CourseColorSpec(bar = Color(0xFFA687F0), bg = Color(0x54A687F0), text = Color(0xFFDFD2FA), solid = Color(0xFF9B7FDF), ongoingBg = Color(0xFF3D305E)),
    CourseColorSpec(bar = Color(0xFFEBB044), bg = Color(0x59EBB044), text = Color(0xFFF7E0B2), solid = Color(0xFFD9A83F), ongoingBg = Color(0xFF544121)),
    CourseColorSpec(bar = Color(0xFF52C28B), bg = Color(0x5452C28B), text = Color(0xFFC4F0DA), solid = Color(0xFF68BE7D), ongoingBg = Color(0xFF295242)),
    CourseColorSpec(bar = Color(0xFFF07373), bg = Color(0x57F07373), text = Color(0xFFFCCBCB), solid = Color(0xFFE57373), ongoingBg = Color(0xFF54292E))
)

/** 兼容引用（默认指向浅色组） */
val CourseColors: List<CourseColorSpec> = CourseColorsLight

/** 按 colorIndex 与深浅模式安全取课程配色（兼容越界与负数下标） */
fun courseColorSpecAt(index: Int, darkTheme: Boolean = false): CourseColorSpec {
    val palette = if (darkTheme) CourseColorsDark else CourseColorsLight
    val len = palette.size
    val normalized = ((index % len) + len) % len
    return palette[normalized]
}

/** WakeUp 风格饱和课程配色（供课程预览圆点与编辑色板使用） */
val CoursePalette: List<Color> = CourseColorsLight.map { it.solid }

private fun buildColorScheme(colors: AppColors, primary: Color) = if (colors.isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = colors.textOnAccent,
        secondary = primary,
        onSecondary = colors.textOnAccent,
        background = colors.pageFallback,
        onBackground = colors.textPrimary,
        surface = colors.sheetBg,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceCard,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.lineStrong,
        error = colors.danger
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = colors.textOnAccent,
        secondary = primary,
        onSecondary = colors.textOnAccent,
        background = colors.pageFallback,
        onBackground = colors.textPrimary,
        surface = colors.sheetBg,
        onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceCard,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.lineStrong,
        error = colors.danger
    )
}

private fun buildTypography(colors: AppColors) = Typography(
    headlineLarge = TextStyle(fontSize = AppFontSize.Display, fontWeight = FontWeight.Bold, letterSpacing = AppTracking.Display, color = colors.textPrimary),
    headlineMedium = TextStyle(fontSize = AppFontSize.Title, fontWeight = FontWeight.Bold, letterSpacing = AppTracking.Title, color = colors.textPrimary),
    titleLarge = TextStyle(fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold, letterSpacing = AppTracking.Headline, color = colors.textPrimary),
    titleMedium = TextStyle(fontSize = AppFontSize.Headline, fontWeight = FontWeight.Medium, letterSpacing = AppTracking.Headline, color = colors.textPrimary),
    bodyLarge = TextStyle(fontSize = AppFontSize.Body, color = colors.textPrimary),
    bodyMedium = TextStyle(fontSize = AppFontSize.Body, color = colors.textPrimary),
    bodySmall = TextStyle(fontSize = AppFontSize.Caption, color = colors.textSecondary),
    labelLarge = TextStyle(fontSize = AppFontSize.Body, fontWeight = FontWeight.Medium, color = colors.textPrimary),
    labelMedium = TextStyle(fontSize = AppFontSize.Caption, color = colors.textSecondary),
    labelSmall = TextStyle(fontSize = AppFontSize.Micro, color = colors.textTertiary)
)

@Composable
fun NEUQTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** 主题强调色（个性化设置 → 主题配色；默认蓝 = #0071E3） */
    primary: Color = PrimaryBlue,
    /** 壁纸沉浸兼容态是否激活（仅经典实色且启用背景时为 true） */
    wallpaperActive: Boolean = false,
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    CompositionLocalProvider(
        LocalAppColors provides appColors,
        LocalWallpaperActive provides wallpaperActive
    ) {
        MaterialTheme(
            colorScheme = buildColorScheme(appColors, primary),
            typography = buildTypography(appColors),
            content = content
        )
    }
}
