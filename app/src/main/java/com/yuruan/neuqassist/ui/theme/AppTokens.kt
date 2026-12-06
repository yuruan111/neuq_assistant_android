package com.yuruan.neuqassist.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 全局设计尺度令牌（对齐鸿蒙 common/theme/Tokens.ets 与 mockup.html）：
 *  - 非网格字号 6 级（课表网格继续走 Personalize.scaleCourseFont）
 *  - 圆角 5 级（课表卡片继续走 Personalize.scheduleCardRadius）
 *  - 间距 6 级
 *  - 轻动效常量 & 纯 Kotlin 视觉计算工具（供 JVM 单测直接覆盖）
 */
object AppFontSize {
    val Display = 30.sp
    val Title = 21.sp
    val Headline = 17.sp
    val Body = 15.sp
    val Caption = 12.sp
    val Micro = 10.sp
}

object AppLineHeight {
    val Body = 22.sp
    val Caption = 18.sp
}

object AppTracking {
    val Display = (-0.84).sp
    val Title = (-0.42).sp
    val Headline = (-0.25).sp
    val Body = (-0.15).sp
    const val TABULAR_NUMS = "tnum"
}

object AppRadius {
    val Xs = 6.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Lg = 22.dp
    val Hero = 26.dp
    val Full = 999.dp
}

object AppSpace {
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 20.dp
    val Space6 = 24.dp
}

object AppMotion {
    const val AnimFast = 150
    const val AnimNormal = 240
    const val PressScale = 0.97f
}

/**
 * 计算全局壁纸保护层上下渐变不透明度：
 *  - 关闭壁纸时全实底（1f, 1f）；
 *  - 浅色模式保持上淡下浓保护；
 *  - 深色模式适当提高遮罩实度（~0.55 → ~0.85），避免暗底图片反衬文字发灰或刺眼。
 */
internal fun computeBackdropOverlayAlphas(
    bgEnabled: Boolean,
    bgDim: Float,
    isDark: Boolean
): Pair<Float, Float> {
    if (!bgEnabled) return 1f to 1f
    val d = bgDim.coerceIn(0.6f, 1f)
    val t = ((d - 0.6f) / 0.4f).coerceIn(0f, 1f)
    return if (isDark) {
        (0.48f + 0.52f * t * t) to (0.74f + 0.26f * t)
    } else {
        (0.32f + 0.68f * t * t) to (0.60f + 0.40f * t)
    }
}

/** AGSL 边缘菲涅尔补光强度（深色模式减半，避免暗底边缘高光过曝） */
internal fun glassFresnelGain(isDark: Boolean): Float = if (isDark) 0.04f else 0.08f

/** 按 Rec.709 亮度对颜色进行去饱和度（保留原色相与透明度，0f=纯灰，1f=原色） */
internal fun desaturateColor(color: Color, saturationFactor: Float): Color {
    val f = saturationFactor.coerceIn(0f, 1f)
    if (f >= 0.999f) return color
    val luma = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return Color(
        red = (luma + (color.red - luma) * f).coerceIn(0f, 1f),
        green = (luma + (color.green - luma) * f).coerceIn(0f, 1f),
        blue = (luma + (color.blue - luma) * f).coerceIn(0f, 1f),
        alpha = color.alpha
    )
}
