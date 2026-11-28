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

/** 默认品牌主色 */
val PrimaryBlue = Color(0xFF007DFF)

@Immutable
data class AppColors(
    val isDark: Boolean,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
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
    val breakLine: Color
)

val LightAppColors = AppColors(
    isDark = false,
    textPrimary = Color(0xFF1F2330),
    textSecondary = Color(0xFF6B7080),
    textTertiary = Color(0xFFA3A7B3),
    textOnAccent = Color(0xFFFFFFFF),
    surfaceGlass = Color(0xA8FFFFFF),
    surfaceCard = Color(0xE6FFFFFF),
    surfaceSubtle = Color(0x0F1F2330),
    sheetBg = Color(0xFFFFFFFF),
    pageFallback = Color(0xFFF3EFF5),
    btnGlass = Color(0xB3FFFFFF),
    toastBg = Color(0xD91F2330),
    scrim = Color(0x730F121A),
    borderGlass = Color(0xBFFFFFFF),
    lineSubtle = Color(0x101F2330),
    lineStrong = Color(0x1F1F2330),
    shadowPanel = Color(0x143C285A),
    glassTint = Color(0x47FFFFFF),
    glassButtonTint = Color(0x5CFFFFFF),
    glassFallback = Color(0xBDFAFBFD),
    glassTopHighlight = Color(0x59FFFFFF),
    glassBorderTL = Color(0xEBFFFFFF),
    glassBorderMid = Color(0x2EFFFFFF),
    glassBorderBR = Color(0xA6FFFFFF),
    glassShadow = Color(0x1F3C285A),
    dockIndicatorHighlight = Color(0x5CFFFFFF),
    dockIndicatorBorderTop = Color(0xB8FFFFFF),
    overlayTop = Color(0xFFFAF6FC),
    overlayBottom = Color(0xFFFDF6FA),
    success = Color(0xFF2E9E6E),
    successBg = Color(0x242E9E6E),
    warning = Color(0xFFC9821E),
    warningBg = Color(0x24C9821E),
    danger = Color(0xFFD84848),
    dangerBg = Color(0x24D84848),
    info = Color(0xFF3B74CC),
    infoBg = Color(0x243B74CC),
    campusSouthBg = Color(0x26D3962A),
    campusSouthText = Color(0xFF80550C),
    campusMainBg = Color(0x264A7BD0),
    campusMainText = Color(0xFF2A4F8F),
    badgeRest = Color(0xFFFA5151),
    badgeWork = Color(0xFF576B95),
    gridDashNormal = Color(0x121F2330),
    gridDashSolid = Color(0x211F2330),
    pastBg = Color(0x88E5E7EE),
    pastBar = Color(0xFFA7ADBA),
    pastText = Color(0xFF7B8190),
    foldPillBg = Color(0x141F2330),
    breakLine = Color(0x141F2330)
)

val DarkAppColors = AppColors(
    isDark = true,
    textPrimary = Color(0xFFECEDF2),
    textSecondary = Color(0xFFA4A8B6),
    textTertiary = Color(0xFF6C7080),
    textOnAccent = Color(0xFFFFFFFF),
    surfaceGlass = Color(0x9E1C1E28),
    surfaceCard = Color(0xCC232634),
    surfaceSubtle = Color(0x14FFFFFF),
    sheetBg = Color(0xFF1C1E28),
    pageFallback = Color(0xFF12131A),
    btnGlass = Color(0x1AFFFFFF),
    toastBg = Color(0xE62C3042),
    scrim = Color(0x99000000),
    borderGlass = Color(0x14FFFFFF),
    lineSubtle = Color(0x12FFFFFF),
    lineStrong = Color(0x24FFFFFF),
    shadowPanel = Color(0x40000000),
    glassTint = Color(0x401C1E28),
    glassButtonTint = Color(0x4D232634),
    glassFallback = Color(0xCC1E202C),
    glassTopHighlight = Color(0x24FFFFFF),
    glassBorderTL = Color(0x3DFFFFFF),
    glassBorderMid = Color(0x14FFFFFF),
    glassBorderBR = Color(0x24FFFFFF),
    glassShadow = Color(0x4D000000),
    dockIndicatorHighlight = Color(0x1AFFFFFF),
    dockIndicatorBorderTop = Color(0x2EFFFFFF),
    overlayTop = Color(0xFF0C0C14),
    overlayBottom = Color(0xFF0A0A10),
    success = Color(0xFF56C994),
    successBg = Color(0x3856C994),
    warning = Color(0xFFF0B45A),
    warningBg = Color(0x38F0B45A),
    danger = Color(0xFFF27979),
    dangerBg = Color(0x38F27979),
    info = Color(0xFF72A8F5),
    infoBg = Color(0x3872A8F5),
    campusSouthBg = Color(0x3DE2AA46),
    campusSouthText = Color(0xFFF3D9A6),
    campusMainBg = Color(0x3D6291E2),
    campusMainText = Color(0xFFBFD3F7),
    badgeRest = Color(0xFFFF7A7A),
    badgeWork = Color(0xFF8FAAD9),
    gridDashNormal = Color(0x12FFFFFF),
    gridDashSolid = Color(0x29FFFFFF),
    pastBg = Color(0x662B2E3B),
    pastBar = Color(0xFF5A6072),
    pastText = Color(0xFF7C8194),
    foldPillBg = Color(0x14FFFFFF),
    breakLine = Color(0x12FFFFFF)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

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
    CourseColorSpec(bar = Color(0xFFEF5E38), bg = Color(0x40EF5E38), text = Color(0xFF8C2A12), solid = Color(0xFFF09A3E), ongoingBg = Color(0xFFFAD3C7)),
    CourseColorSpec(bar = Color(0xFFE54D8A), bg = Color(0x40E54D8A), text = Color(0xFF851D4A), solid = Color(0xFFEE6E9F), ongoingBg = Color(0xFFF9CFE0)),
    CourseColorSpec(bar = Color(0xFF1FA692), bg = Color(0x401FA692), text = Color(0xFF10544A), solid = Color(0xFF3FB39B), ongoingBg = Color(0xFFC2EAE3)),
    CourseColorSpec(bar = Color(0xFF3A74E0), bg = Color(0x403A74E0), text = Color(0xFF1D4187), solid = Color(0xFF5B9BE0), ongoingBg = Color(0xFFC9DCFA)),
    CourseColorSpec(bar = Color(0xFF7D59D9), bg = Color(0x407D59D9), text = Color(0xFF422585), solid = Color(0xFF9B7FDF), ongoingBg = Color(0xFFDCD1F8)),
    CourseColorSpec(bar = Color(0xFFDB9214), bg = Color(0x45DB9214), text = Color(0xFF754904), solid = Color(0xFFD9A83F), ongoingBg = Color(0xFFF7E1B5)),
    CourseColorSpec(bar = Color(0xFF2AA368), bg = Color(0x402AA368), text = Color(0xFF15573C), solid = Color(0xFF68BE7D), ongoingBg = Color(0xFFC5EBDA)),
    CourseColorSpec(bar = Color(0xFFE04848), bg = Color(0x40E04848), text = Color(0xFF821C1C), solid = Color(0xFFE57373), ongoingBg = Color(0xFFF8CCCC))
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
    headlineLarge = TextStyle(fontSize = AppFontSize.Display, fontWeight = FontWeight.Bold, color = colors.textPrimary),
    headlineMedium = TextStyle(fontSize = AppFontSize.Title, fontWeight = FontWeight.Bold, color = colors.textPrimary),
    titleLarge = TextStyle(fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold, color = colors.textPrimary),
    titleMedium = TextStyle(fontSize = AppFontSize.Headline, fontWeight = FontWeight.Medium, color = colors.textPrimary),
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
    /** 主题强调色（个性化设置 → 主题配色；默认蓝 = #007DFF） */
    primary: Color = PrimaryBlue,
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = buildColorScheme(appColors, primary),
            typography = buildTypography(appColors),
            content = content
        )
    }
}
