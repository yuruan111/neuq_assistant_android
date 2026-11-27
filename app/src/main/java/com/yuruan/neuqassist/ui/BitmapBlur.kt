package com.yuruan.neuqassist.ui

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 纯 Kotlin 可分离 BoxBlur 工具（用于 API 24-30 静态壁纸兼容模糊）。
 *
 * 先将源图降采样至短边约 180px，再执行多趟水平+垂直盒式模糊，
 * 全流程捕获异常并在非法输入时安全返回 null / false，避免 OOM 或崩溃。
 */
internal fun boxBlurPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    passes: Int = 3
): Boolean {
    if (width <= 0 || height <= 0 || radius <= 0 || passes <= 0) return false
    val total = width.toLong() * height.toLong()
    if (total <= 0L || pixels.size.toLong() < total) return false

    val count = total.toInt()
    val scratch = IntArray(count)
    val window = radius * 2 + 1
    val half = window / 2

    repeat(passes) {
        // 水平方向模糊：pixels -> scratch
        for (y in 0 until height) {
            val rowOffset = y * width
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (k in -radius..radius) {
                val px = pixels[rowOffset + k.coerceIn(0, width - 1)]
                sumA += (px ushr 24) and 0xFF
                sumR += (px ushr 16) and 0xFF
                sumG += (px ushr 8) and 0xFF
                sumB += px and 0xFF
            }
            for (x in 0 until width) {
                scratch[rowOffset + x] =
                    (((sumA + half) / window) shl 24) or
                    (((sumR + half) / window) shl 16) or
                    (((sumG + half) / window) shl 8) or
                    ((sumB + half) / window)
                val addIdx = rowOffset + (x + radius + 1).coerceIn(0, width - 1)
                val remIdx = rowOffset + (x - radius).coerceIn(0, width - 1)
                val addPx = pixels[addIdx]
                val remPx = pixels[remIdx]
                sumA += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
                sumR += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                sumG += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                sumB += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }

        // 垂直方向模糊：scratch -> pixels
        for (x in 0 until width) {
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (k in -radius..radius) {
                val px = scratch[k.coerceIn(0, height - 1) * width + x]
                sumA += (px ushr 24) and 0xFF
                sumR += (px ushr 16) and 0xFF
                sumG += (px ushr 8) and 0xFF
                sumB += px and 0xFF
            }
            for (y in 0 until height) {
                pixels[y * width + x] =
                    (((sumA + half) / window) shl 24) or
                    (((sumR + half) / window) shl 16) or
                    (((sumG + half) / window) shl 8) or
                    ((sumB + half) / window)
                val addPx = scratch[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                val remPx = scratch[(y - radius).coerceIn(0, height - 1) * width + x]
                sumA += ((addPx ushr 24) and 0xFF) - ((remPx ushr 24) and 0xFF)
                sumR += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                sumG += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                sumB += (addPx and 0xFF) - (remPx and 0xFF)
            }
        }
    }
    return true
}

/** 降采样并对壁纸执行柔和 BoxBlur；异常或非法输入安全返回 null */
fun blurWallpaperBitmap(
    source: Bitmap?,
    targetShortSide: Int = 180,
    radius: Int = 6,
    passes: Int = 3
): Bitmap? {
    if (source == null || source.isRecycled) return null
    val srcW = source.width
    val srcH = source.height
    if (srcW <= 0 || srcH <= 0 || targetShortSide <= 0 || radius <= 0 || passes <= 0) return null

    return try {
        val shortSide = min(srcW, srcH)
        val scale = if (shortSide > targetShortSide) targetShortSide.toFloat() / shortSide else 1f
        val dstW = max(1, (srcW * scale).roundToInt())
        val dstH = max(1, (srcH * scale).roundToInt())

        val scaled = Bitmap.createScaledBitmap(source, dstW, dstH, true)
        val work = if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
            if (scaled !== source) scaled.recycle()
            copy
        } ?: return null

        val pixels = IntArray(dstW * dstH)
        work.getPixels(pixels, 0, dstW, 0, 0, dstW, dstH)
        if (!boxBlurPixels(pixels, dstW, dstH, radius, passes)) {
            work.recycle()
            return null
        }
        work.setPixels(pixels, 0, dstW, 0, 0, dstW, dstH)
        work
    } catch (_: Throwable) {
        null
    }
}
