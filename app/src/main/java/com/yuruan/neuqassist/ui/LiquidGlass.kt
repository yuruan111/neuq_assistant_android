package com.yuruan.neuqassist.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.glassFresnelGain
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

/** 液态玻璃分级渲染能力 */
enum class LiquidGlassTier {
    AGSL_REFRACTION,
    BLUR_ONLY,
    SPECULAR_FALLBACK
}

/** 按系统版本与 Shader 支持度决定渲染档位（纯函数，供 JVM 单测直接覆盖） */
internal fun resolveLiquidGlassTier(
    sdkInt: Int,
    shaderSupported: Boolean = true
): LiquidGlassTier = when {
    sdkInt >= 33 && shaderSupported -> LiquidGlassTier.AGSL_REFRACTION
    sdkInt >= 31 -> LiquidGlassTier.BLUR_ONLY
    else -> LiquidGlassTier.SPECULAR_FALLBACK
}

/**
 * 底层内容采样载体：仅包裹处于液态玻璃浮层之下方的兄弟节点。
 * 悬浮玻璃组件通过读取 `layer` 并按自身与采样根容器在屏幕坐标的差值反向平移采样，
 * 避免循环自采样死循环。
 */
@Stable
class LiquidGlassBackdrop(val layer: GraphicsLayer) {
    var originInRoot by mutableStateOf(Offset.Zero)
    var version by mutableIntStateOf(0)
}

@Composable
fun rememberLiquidGlassBackdrop(): LiquidGlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdrop(layer) }
}

/** 录制单层背景到 GraphicsLayer（仅在启用实时玻璃的 API 31+ 下录制，避免低版本额外开销） */
fun Modifier.recordBackdrop(
    backdrop: LiquidGlassBackdrop,
    enabled: Boolean,
    renderDirectly: Boolean = true
): Modifier = this
    .onGloballyPositioned { backdrop.originInRoot = it.positionInRoot() }
    .drawWithCache {
        val cacheScope = this
        onDrawWithContent {
            if (enabled) {
                backdrop.version
                with(cacheScope) {
                    backdrop.layer.record {
                        drawContent()
                    }
                }
                if (renderDirectly) {
                    drawLayer(backdrop.layer)
                }
            } else if (renderDirectly) {
                drawContent()
            }
        }
    }

/** 将底层壁纸图层与当前页面内容合并录制进内容图层（无嵌套 record、无自采样） */
fun Modifier.recordCompositeBackdrop(
    wallpaperBackdrop: LiquidGlassBackdrop,
    contentBackdrop: LiquidGlassBackdrop,
    enabled: Boolean
): Modifier = this
    .onGloballyPositioned { contentBackdrop.originInRoot = it.positionInRoot() }
    .drawWithCache {
        val cacheScope = this
        onDrawWithContent {
            if (enabled) {
                wallpaperBackdrop.version
                contentBackdrop.version
                with(cacheScope) {
                    contentBackdrop.layer.record {
                        drawLayer(wallpaperBackdrop.layer)
                        drawContent()
                    }
                }
                drawLayer(contentBackdrop.layer)
            } else {
                drawContent()
            }
        }
    }

/** 按压弹簧缩放修饰符（供液态玻璃胶囊与内部分段按钮共用） */
@Composable
fun Modifier.glassPressBounce(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = AppMotion.PressScale
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "glassPressBounce"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 局部苹果 Liquid Glass（液态玻璃）表面容器：
 *  - API 33+：实时采样底层图层 + BlurEffect + AGSL 圆角矩形 SDF 边缘折射/微色散/提饱和度/菲涅尔光感；
 *  - API 31-32：实时采样底层图层 + BlurEffect；
 *  - API 24-30 或 Shader/RenderEffect 异常时：自动降级为高质感冷白半透明光感表面，绝不崩溃或黑屏；
 *  - 全版本通用：左上→右下定向镜面高光描边 + 顶部内反光薄层 + 柔和悬浮投影。
 */
@Composable
fun LiquidGlassSurface(
    backdrop: LiquidGlassBackdrop?,
    shape: Shape,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 14.dp,
    tint: ComposeColor? = null,
    refractionStrength: Dp = 14.dp,
    shadowElevation: Dp = 10.dp,
    pressable: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val resolvedTint = tint ?: colors.glassTint
    val density = LocalDensity.current
    var selfOrigin by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
    val cornerPx = with(density) { cornerRadius.toPx() }.coerceAtLeast(1f)
    val refractPx = with(density) { refractionStrength.toPx() }.coerceAtLeast(1f)
    val fresnelGain = glassFresnelGain(colors.isDark)

    // 按 (width, height, cornerRadius, isDark) 缓存 RuntimeShader，避免每帧重复编译；失败安全降级
    val cachedShader = remember(sizePx.width, sizePx.height, cornerPx.roundToInt(), colors.isDark) {
        if (backdrop != null && Build.VERSION.SDK_INT >= 33 && sizePx.width > 0 && sizePx.height > 0) {
            try {
                RuntimeShader(LIQUID_GLASS_AGSL).apply {
                    setFloatUniform("size", sizePx.width.toFloat(), sizePx.height.toFloat())
                    setFloatUniform("cornerRadius", cornerPx)
                    setFloatUniform("refractionPx", refractPx)
                    setFloatUniform("fresnelGain", fresnelGain)
                }
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val tier = if (backdrop == null) {
        LiquidGlassTier.SPECULAR_FALLBACK
    } else {
        resolveLiquidGlassTier(
            sdkInt = Build.VERSION.SDK_INT,
            shaderSupported = cachedShader != null || sizePx.width <= 0 || sizePx.height <= 0
        )
    }

    val composeEffect: ComposeRenderEffect? = remember(
        tier,
        sizePx.width,
        sizePx.height,
        cornerPx.roundToInt(),
        blurPx.roundToInt(),
        refractPx.roundToInt(),
        cachedShader
    ) {
        if (Build.VERSION.SDK_INT < 31 || tier == LiquidGlassTier.SPECULAR_FALLBACK) {
            null
        } else {
            createGlassComposeRenderEffect(
                tier = tier,
                shader = cachedShader,
                widthPx = sizePx.width,
                heightPx = sizePx.height,
                blurPx = blurPx
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val bounceModifier = if (pressable && onClick != null) {
        Modifier.glassPressBounce(interactionSource, enabled = true)
    } else {
        Modifier
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(bounceModifier)
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
            .clip(shape)
            .then(clickModifier)
            .onGloballyPositioned { coords ->
                selfOrigin = coords.positionInRoot()
                sizePx = coords.size
            },
        contentAlignment = contentAlignment
    ) {
        // 1. 底层实时采样（API 31+）或低版本/异常降级半透明兜底
        if (tier != LiquidGlassTier.SPECULAR_FALLBACK && backdrop != null && composeEffect != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        renderEffect = composeEffect
                    }
                    .drawBehind {
                        backdrop.version
                        val dx = selfOrigin.x - backdrop.originInRoot.x
                        val dy = selfOrigin.y - backdrop.originInRoot.y
                        translate(left = -dx, top = -dy) {
                            drawLayer(backdrop.layer)
                        }
                    }
                    .background(resolvedTint)
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.glassFallback)
            )
        }

        // 2. 全版本通用顶部内反光 + 定向镜面高光描边
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.glassTopHighlight,
                        0.45f to ComposeColor.Transparent
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        0f to colors.glassBorderTL,
                        0.38f to colors.glassBorderMid,
                        0.62f to colors.glassBorderMid,
                        1f to colors.glassBorderBR
                    ),
                    shape = shape
                )
        )

        // 3. 清晰前景内容
        content()
    }
}

@RequiresApi(31)
private fun createGlassComposeRenderEffect(
    tier: LiquidGlassTier,
    shader: RuntimeShader?,
    widthPx: Int,
    heightPx: Int,
    blurPx: Float
): ComposeRenderEffect? {
    val blurEffect = try {
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    } catch (_: Throwable) {
        return null
    }
    if (tier != LiquidGlassTier.AGSL_REFRACTION || Build.VERSION.SDK_INT < 33 ||
        shader == null || widthPx <= 0 || heightPx <= 0
    ) {
        return try {
            blurEffect.asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }
    return try {
        val shaderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
        RenderEffect.createChainEffect(shaderEffect, blurEffect).asComposeRenderEffect()
    } catch (_: Throwable) {
        try {
            blurEffect.asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }
}

private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;
uniform float refractionPx;
uniform float fresnelGain;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float r = clamp(cornerRadius, 1.0, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    float bezel = max(refractionPx, 1.0);
    float edgeT = clamp(1.0 + d / bezel, 0.0, 1.0);
    float lens = edgeT * edgeT * (3.0 - 2.0 * edgeT);

    float2 q = abs(p) - halfSize + r;
    float2 s = sign(p);
    float2 grad = (q.x > 0.0 || q.y > 0.0)
        ? s * normalize(max(q, float2(0.0001)))
        : ((q.x > q.y) ? float2(s.x, 0.0) : float2(0.0, s.y));
    float gLen = length(grad);
    float2 n = gLen > 0.001 ? grad / gLen : float2(0.0);

    float2 minUv = float2(0.5);
    float2 maxUv = max(size - float2(0.5), minUv);
    float2 baseUv = clamp(fragCoord - n * (lens * refractionPx * 0.62), minUv, maxUv);

    float ca = lens * 1.35;
    float2 uvR = clamp(baseUv + n * ca, minUv, maxUv);
    float2 uvB = clamp(baseUv - n * ca, minUv, maxUv);

    half4 cG = content.eval(baseUv);
    half rCh = content.eval(uvR).r;
    half bCh = content.eval(uvB).b;
    half3 col = half3(rCh, cG.g, bCh);

    float luma = dot(col, half3(0.2126, 0.7152, 0.0722));
    col = clamp(mix(half3(luma), col, 1.15), 0.0, 1.0);

    float fresnel = lens * clamp(dot(-n, normalize(float2(-0.7, -0.7))) * 0.5 + 0.5, 0.25, 1.0);
    col = clamp(col + half3(fresnel * fresnelGain), 0.0, 1.0);
    return half4(col, cG.a);
}
"""
