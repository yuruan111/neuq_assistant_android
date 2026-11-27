package com.yuruan.neuqassist.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 主题 —— 对应 HarmonyOS 端 AppScope/entry 资源的配色
 *
 * 原端为浅色渐变（#F2F3F5 → #E9EBF8）+ 内容保护层；Android 端沿用同一基调。
 */

/** 主色（原端 #007DFF） */
val PrimaryBlue = Color(0xFF007DFF)

/** 文本主色（原端 #182431） */
val TextPrimary = Color(0xFF182431)

/** 文本次色（原端 #66182431） */
val TextSecondary = Color(0x66182431)

/** 文本三级色（原端 #99182431） */
val TextTertiary = Color(0x99182431)

/** 卡片背景（原端 #FFFFFF） */
val CardBg = Color(0xFFFFFFFF)

/** 页面背景（原端 #F2F3F5） */
val PageBg = Color(0xFFF2F3F5)

/** 浅灰背景（原端 #F1F3F5 / #F7F8FA） */
val SurfaceLight = Color(0xFFF1F3F5)
val SurfaceGrey = Color(0xFFF7F8FA)

/** 错误红（原端 #E53935 / #D83931） */
val ErrorRed = Color(0xFFE53935)
val ErrorRedDeep = Color(0xFFD83931)

/** 警示橙（原端 #B26A00） */
val WarnOrange = Color(0xFFB26A00)
val WarnBg = Color(0xFFFFF4E0)

/** 校区徽标配色 */
val CampusSouthBg = Color(0xFFFAEEDA)
val CampusSouthText = Color(0xFF854F0B)
val CampusMainBg = Color(0xFFE6F1FB)
val CampusMainText = Color(0xFF185FA5)

/** 网格线 */
val GridLineLight = Color(0x1F182431)
val GridLineSolid = Color(0x40182431)
val FrameLine = Color(0x4D182431)

/** 课表视觉设计令牌（对齐 mockup.html 与鸿蒙端 ScheduleTheme.ets） */
val ScheduleTextPrimary = Color(0xFF1F2330)
val ScheduleTextSecondary = Color(0xFF6B7080)
val ScheduleTextTertiary = Color(0xFFA3A7B3)

val ScheduleGridDashNormal = Color(0x121F2330) // ~7%
val ScheduleGridDashSolid = Color(0x211F2330)  // ~13%

val SchedulePanelBg = Color(0xA8FFFFFF)        // ~66%
val SchedulePanelShadow = Color(0x163C285A)
val ScheduleOverlayTop = Color(0xFFFAF6FC)
val ScheduleOverlayBottom = Color(0xFFFDF6FA)

val GlassBorderTopLeft = Color(0xEBFFFFFF)     // 0.92
val GlassBorderMid = Color(0x2EFFFFFF)         // 0.18
val GlassBorderBottomRight = Color(0xA6FFFFFF) // 0.65
val GlassTopHighlight = Color(0x59FFFFFF)      // 0.35
val GlassFallbackSurface = Color(0xBDFAFBFD)   // ~74% 冷白兜底
val GlassShadowColor = Color(0x1F3C285A)

val ScheduleRestBadge = Color(0xFFFA5151)
val ScheduleWorkBadge = Color(0xFF576B95)

val SchedulePastBg = Color(0x88E5E7EE)
val SchedulePastBar = Color(0xFFA7ADBA)
val SchedulePastText = Color(0xFF7B8190)
val ScheduleFoldPillBg = Color(0x141F2330)
val ScheduleBreakLine = Color(0x141F2330)

/** 课程配色规格：bar 左侧色条 / bg 柔和浅底 / text 深色文字 / solid 经典实色 */
data class CourseColorSpec(
    val bar: Color,
    val bg: Color,
    val text: Color,
    val solid: Color
)

/**
 * 8 组课程配色（下标 0..7 与既有 CoursePalette 一一对应，无需迁移旧数据）：
 *  0 珊瑚橙 / 1 柔粉 / 2 青碧 / 3 晴蓝 / 4 柔紫 / 5 琥珀 / 6 青绿 / 7 浅绯
 */
val CourseColors: List<CourseColorSpec> = listOf(
    CourseColorSpec(bar = Color(0xFFE36B4B), bg = Color(0x26E36B4B), text = Color(0xFF963822), solid = Color(0xFFF09A3E)),
    CourseColorSpec(bar = Color(0xFFD85E8F), bg = Color(0x26D85E8F), text = Color(0xFF8C2752), solid = Color(0xFFEE6E9F)),
    CourseColorSpec(bar = Color(0xFF2E9E8C), bg = Color(0x262E9E8C), text = Color(0xFF1A5E53), solid = Color(0xFF3FB39B)),
    CourseColorSpec(bar = Color(0xFF4A7BD0), bg = Color(0x264A7BD0), text = Color(0xFF2A4F8F), solid = Color(0xFF5B9BE0)),
    CourseColorSpec(bar = Color(0xFF8264CC), bg = Color(0x268264CC), text = Color(0xFF4B328A), solid = Color(0xFF9B7FDF)),
    CourseColorSpec(bar = Color(0xFFD3962A), bg = Color(0x2BD3962A), text = Color(0xFF80550C), solid = Color(0xFFD9A83F)),
    CourseColorSpec(bar = Color(0xFF3E9B6E), bg = Color(0x263E9B6E), text = Color(0xFF21614A), solid = Color(0xFF68BE7D)),
    CourseColorSpec(bar = Color(0xFFD45858), bg = Color(0x26D45858), text = Color(0xFF8A2828), solid = Color(0xFFE57373))
)

/** 按 colorIndex 安全取课程配色（兼容越界与负数下标） */
fun courseColorSpecAt(index: Int): CourseColorSpec {
    val len = CourseColors.size
    val normalized = ((index % len) + len) % len
    return CourseColors[normalized]
}

/** WakeUp 风格饱和课程配色（保留供课程预览圆点与编辑色板使用） */
val CoursePalette: List<Color> = CourseColors.map { it.solid }

private val LightColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    secondary = PrimaryBlue,
    background = PageBg,
    onBackground = TextPrimary,
    surface = CardBg,
    onSurface = TextPrimary,
    error = ErrorRed
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    headlineMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    titleLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, color = TextPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, color = TextPrimary),
    bodySmall = TextStyle(fontSize = 12.sp, color = TextSecondary),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, color = TextSecondary),
    labelSmall = TextStyle(fontSize = 11.sp, color = TextTertiary)
)

@Composable
fun NEUQTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    /** 主题强调色（个性化设置 → 主题配色；默认蓝 = 原端 #007DFF，由调用方按预设传入） */
    primary: Color = PrimaryBlue,
    content: @Composable () -> Unit
) {
    // 原端仅浅色主题（深色资源存在但主流程为浅色），此处固定浅色保证视觉一致；
    // 强调色统一走 MaterialTheme.colorScheme.primary，底栏选中态 / 按钮 / 滑块 /
    // 开关 / 课表今日态等全部联动，正文深色不随主题变化
    MaterialTheme(
        colorScheme = LightColors.copy(primary = primary, secondary = primary),
        typography = AppTypography,
        content = content
    )
}

/** 通用尺寸 */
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
