package com.yuruan.neuqassist.ui.theme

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
import androidx.compose.ui.unit.dp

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
    CourseColorSpec(bar = Color(0xFFE36B4B), bg = Color(0x26E36B4B), text = Color(0xFF963822), solid = Color(0xFFF09A3E), ongoingBg = Color(0xFFF8DBD4)),
    CourseColorSpec(bar = Color(0xFFD85E8F), bg = Color(0x26D85E8F), text = Color(0xFF8C2752), solid = Color(0xFFEE6E9F), ongoingBg = Color(0xFFF6D8E4)),
    CourseColorSpec(bar = Color(0xFF2E9E8C), bg = Color(0x262E9E8C), text = Color(0xFF1A5E53), solid = Color(0xFF3FB39B), ongoingBg = Color(0xFFCDE8E3)),
    CourseColorSpec(bar = Color(0xFF4A7BD0), bg = Color(0x264A7BD0), text = Color(0xFF2A4F8F), solid = Color(0xFF5B9BE0), ongoingBg = Color(0xFFD4DFF4)),
    CourseColorSpec(bar = Color(0xFF8264CC), bg = Color(0x268264CC), text = Color(0xFF4B328A), solid = Color(0xFF9B7FDF), ongoingBg = Color(0xFFE1DAF3)),
    CourseColorSpec(bar = Color(0xFFD3962A), bg = Color(0x2BD3962A), text = Color(0xFF80550C), solid = Color(0xFFD9A83F), ongoingBg = Color(0xFFF4E6CC)),
    CourseColorSpec(bar = Color(0xFF3E9B6E), bg = Color(0x263E9B6E), text = Color(0xFF21614A), solid = Color(0xFF68BE7D), ongoingBg = Color(0xFFD3EBDD)),
    CourseColorSpec(bar = Color(0xFFD45858), bg = Color(0x26D45858), text = Color(0xFF8A2828), solid = Color(0xFFE57373), ongoingBg = Color(0xFFF5D7D7))
)

/** 8 组深色课程配色（对齐 mockup_dark.png 与 mockup.html body.dark，~24-26% 半透明底 + 高亮同色文字 + 深色进行中实底） */
val CourseColorsDark: List<CourseColorSpec> = listOf(
    CourseColorSpec(bar = Color(0xFFF08062), bg = Color(0x42F08062), text = Color(0xFFF8C8B9), solid = Color(0xFFF09A3E), ongoingBg = Color(0xFF4A2B24)),
    CourseColorSpec(bar = Color(0xFFEB7AA8), bg = Color(0x42EB7AA8), text = Color(0xFFF7C4DA), solid = Color(0xFFEE6E9F), ongoingBg = Color(0xFF472638)),
    CourseColorSpec(bar = Color(0xFF42BBAE), bg = Color(0x3D42BBAE), text = Color(0xFFB5EAE0), solid = Color(0xFF3FB39B), ongoingBg = Color(0xFF204540)),
    CourseColorSpec(bar = Color(0xFF6291E2), bg = Color(0x3D6291E2), text = Color(0xFFBFD3F7), solid = Color(0xFF5B9BE0), ongoingBg = Color(0xFF263957)),
    CourseColorSpec(bar = Color(0xFF9F84E3), bg = Color(0x3D9F84E3), text = Color(0xFFD6C8F7), solid = Color(0xFF9B7FDF), ongoingBg = Color(0xFF382D54)),
    CourseColorSpec(bar = Color(0xFFE2AA46), bg = Color(0x42E2AA46), text = Color(0xFFF3D9A6), solid = Color(0xFFD9A83F), ongoingBg = Color(0xFF4A3A20)),
    CourseColorSpec(bar = Color(0xFF54B484), bg = Color(0x3D54B484), text = Color(0xFFBDE8D1), solid = Color(0xFF68BE7D), ongoingBg = Color(0xFF2B4A3E)),
    CourseColorSpec(bar = Color(0xFFE87474), bg = Color(0x42E87474), text = Color(0xFFF7C2C2), solid = Color(0xFFE57373), ongoingBg = Color(0xFF4A272B))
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

// ===== 过渡期保留旧常量（A2-A4 逐步替换后于 A5 清零并删除） =====
val TextPrimary = Color(0xFF182431)
val TextSecondary = Color(0x66182431)
val TextTertiary = Color(0x99182431)
val CardBg = Color(0xFFFFFFFF)
val PageBg = Color(0xFFF2F3F5)
val SurfaceLight = Color(0xFFF1F3F5)
val SurfaceGrey = Color(0xFFF7F8FA)
val ErrorRed = Color(0xFFE53935)
val ErrorRedDeep = Color(0xFFD83931)
val WarnOrange = Color(0xFFB26A00)
val WarnBg = Color(0xFFFFF4E0)
val CampusSouthBg = Color(0xFFFAEEDA)
val CampusSouthText = Color(0xFF854F0B)
val CampusMainBg = Color(0xFFE6F1FB)
val CampusMainText = Color(0xFF185FA5)
val ScheduleTextPrimary = Color(0xFF1F2330)
val ScheduleTextSecondary = Color(0xFF6B7080)
val ScheduleTextTertiary = Color(0xFFA3A7B3)
val ScheduleGridDashNormal = Color(0x121F2330)
val ScheduleGridDashSolid = Color(0x211F2330)
val SchedulePanelBg = Color(0xA8FFFFFF)
val SchedulePanelShadow = Color(0x163C285A)
val ScheduleOverlayTop = Color(0xFFFAF6FC)
val ScheduleOverlayBottom = Color(0xFFFDF6FA)
val GlassBorderTopLeft = Color(0xEBFFFFFF)
val GlassBorderMid = Color(0x2EFFFFFF)
val GlassBorderBottomRight = Color(0xA6FFFFFF)
val GlassTopHighlight = Color(0x59FFFFFF)
val GlassFallbackSurface = Color(0xBDFAFBFD)
val GlassShadowColor = Color(0x1F3C285A)
val ScheduleRestBadge = Color(0xFFFA5151)
val ScheduleWorkBadge = Color(0xFF576B95)
val SchedulePastBg = Color(0x88E5E7EE)
val SchedulePastBar = Color(0xFFA7ADBA)
val SchedulePastText = Color(0xFF7B8190)
val ScheduleFoldPillBg = Color(0x141F2330)
val ScheduleBreakLine = Color(0x141F2330)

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
    darkTheme: Boolean = false,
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

/** 过渡期通用尺寸（新组件请优先使用 AppTokens.kt 中的 AppSpace / AppRadius / AppFontSize） */
object Dimens {
    val screenPadding = 16.dp
    val cardPadding = 12.dp
    val cardRadius = 12.dp
    val chipRadius = 16.dp
    val smallRadius = 8.dp
    val gapSmall = 6.dp
    val gapMedium = 10.dp
    val gapLarge = 12.dp
}
