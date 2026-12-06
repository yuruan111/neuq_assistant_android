package com.yuruan.neuqassist.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.LiquidGlassSurface
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppLineHeight
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.AppTracking
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.LocalWallpaperActive

enum class StatusKind { Info, Success, Warning, Danger }

enum class PageHeaderStyle { Large, Compact }

/**
 * 统一内容面板（消除多卡玻璃泛滥）：柔和态为纯白 surfaceCard + 中性柔影；壁纸沉浸态过渡为 77% 轻玻璃 + 镜面高光描边。
 */
@Composable
fun UnifiedPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppRadius.Lg,
    padding: PaddingValues = PaddingValues(0.dp),
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val useWallpaperGlass = backgroundColor == null && wpActive
    val shape = RoundedCornerShape(cornerRadius)
    val bg = backgroundColor ?: if (useWallpaperGlass) colors.wpUnifiedPanelBg else colors.surfaceCard
    val topHighlightColor = colors.wpPanelTopHighlight
    val panelMod = modifier
        .fillMaxWidth()
        .shadow(
            elevation = when {
                colors.isDark -> 4.dp
                useWallpaperGlass -> 10.dp
                else -> 8.dp
            },
            shape = shape,
            clip = false,
            ambientColor = colors.shadowPanel,
            spotColor = colors.shadowPanel
        )
        .clip(shape)
        .background(bg, shape)
        .then(
            when {
                useWallpaperGlass -> Modifier
                    .border(BorderStroke(1.dp, colors.wpPanelBorder), shape)
                    .drawWithContent {
                        drawContent()
                        val stroke = 1.dp.toPx()
                        drawLine(
                            color = topHighlightColor,
                            start = Offset(0f, stroke / 2f),
                            end = Offset(size.width, stroke / 2f),
                            strokeWidth = stroke
                        )
                    }
                colors.isDark -> Modifier.border(BorderStroke(0.5.dp, colors.hairline), shape)
                else -> Modifier
            }
        )
    Column(modifier = panelMod.padding(padding), content = content)
}

/**
 * 通用内容卡片容器（由厚重半透明白玻璃升级为干净纯白面 + 极细发丝描边，兼容全应用各子页面）。
 */
@Composable
fun AppGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = AppRadius.Lg,
    padding: PaddingValues = PaddingValues(AppSpace.Space4),
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = backgroundColor ?: colors.surfaceCard
    val interactionSource = remember { MutableInteractionSource() }

    val baseMod = modifier
        .fillMaxWidth()
        .then(
            if (onClick != null) {
                Modifier.glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
            } else {
                Modifier
            }
        )
        .shadow(
            elevation = if (colors.isDark) 4.dp else 6.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.shadowPanel,
            spotColor = colors.shadowPanel
        )
        .clip(shape)
        .background(bg, shape)
        .border(BorderStroke(0.5.dp, colors.hairline), shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )

    Column(modifier = baseMod.padding(padding), content = content)
}

/** 实时会话状态呼吸圆点（绿点呼吸 / 警示橙点 / 静态灰点） */
@Composable
fun LiveStatusDot(
    active: Boolean,
    modifier: Modifier = Modifier,
    warning: Boolean = false
) {
    val colors = LocalAppColors.current
    val pulse = rememberInfiniteTransition(label = "liveDotPulse")
    val haloScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "liveDotHaloScale"
    )
    val haloAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "liveDotHaloAlpha"
    )
    val dotColor = when {
        active -> colors.liveDot
        warning -> colors.warning
        else -> colors.textQuaternary
    }
    Box(
        modifier = modifier.size(12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .size((7f * haloScale).dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = haloAlpha))
            )
        }
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

/** Apple 风格分段控制条（浅灰轨道 + 纯白悬浮胶囊选中项） */
@Composable
fun AppleSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val pillShape = RoundedCornerShape(AppRadius.Full)
    val trackBg = if (wpActive) colors.wpSegTrackBg else colors.surfaceSubtle
    val activeBg = if (wpActive) colors.wpSegActiveBg else colors.surfaceCard
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(trackBg, pillShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val bgColor by animateColorAsState(
                targetValue = if (selected) activeBg else Color.Transparent,
                animationSpec = tween(AppMotion.AnimFast),
                label = "appleSegBg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 28.dp else 34.dp)
                    .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 2.dp,
                                shape = pillShape,
                                clip = false,
                                ambientColor = colors.shadowPanel,
                                spotColor = colors.shadowPanel
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(pillShape)
                    .background(bgColor, pillShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onSelect(index) }
                    .padding(horizontal = AppSpace.Space2),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = AppFontSize.Caption,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** 滚动时淡入的收起态毛玻璃紧凑顶栏（仅采样底层 backdrop，绝不自采样） */
@Composable
fun CollapsingGlassTopBar(
    title: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
    backdrop: LiquidGlassBackdrop? = null,
    trailing: (@Composable BoxScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(AppMotion.AnimNormal)),
        exit = fadeOut(tween(AppMotion.AnimFast)),
        modifier = modifier.fillMaxWidth()
    ) {
        LiquidGlassSurface(
            backdrop = backdrop,
            shape = RectangleShape,
            cornerRadius = 0.dp,
            blurRadius = 18.dp,
            tint = if (wpActive) colors.wpCompactNavTint else colors.pageFallback.copy(alpha = 0.78f),
            refractionStrength = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = AppSpace.Space3)) {
                Text(
                    text = title,
                    fontSize = AppFontSize.Headline,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = AppTracking.Headline,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (trailing != null) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        content = trailing
                    )
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.hairline,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

/** 统一页头：支持 Large（首页 Tab，-0.028em 负字距）与 Compact（二级全屏页） */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    subtitleColor: Color? = null,
    style: PageHeaderStyle = PageHeaderStyle.Large,
    onBack: (() -> Unit)? = null,
    subtitleContent: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val resolvedSubColor = subtitleColor ?: if (wpActive) colors.wpChromeTextSecondary else colors.textSecondary
    if (style == PageHeaderStyle.Large) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = AppSpace.Space4,
                    end = AppSpace.Space4,
                    top = AppSpace.Space2,
                    bottom = AppSpace.Space3
                ),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = AppFontSize.Display,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = AppTracking.Display,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleContent != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = subtitleContent
                    )
                } else if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.Medium,
                        color = resolvedSubColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                    content = trailing
                )
            }
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpace.Space2, vertical = AppSpace.Space2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    val backInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassPressBounce(backInteraction, pressedScale = 0.92f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                onClick = onBack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = AppSpace.Space1)
                ) {
                    Text(
                        text = title,
                        fontSize = AppFontSize.Headline,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = AppTracking.Headline,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            fontSize = AppFontSize.Micro,
                            color = resolvedSubColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1),
                        content = trailing
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

/** 顶栏玻璃图标钮（采样 wallpaperBackdrop，绝不自采样；低版本自动兜底） */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LiquidGlassBackdrop? = null,
    size: Dp = 36.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        cornerRadius = size / 2,
        blurRadius = 16.dp,
        tint = colors.glassButtonTint,
        refractionStrength = 10.dp,
        shadowElevation = 6.dp,
        pressable = true,
        onClick = onClick,
        modifier = modifier.size(size),
        content = content
    )
}

/** 柔和灰底次级药丸按钮（全圆角 + 按压微缩，无硬边框） */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textColor: Color? = null,
    compact: Boolean = false,
    fillMaxWidth: Boolean = true
) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AppRadius.Full)
    val fg = when {
        !enabled -> colors.textTertiary
        textColor != null -> textColor
        else -> colors.textPrimary
    }
    Box(
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .height(if (compact) 36.dp else 44.dp)
            .glassPressBounce(interactionSource, enabled = enabled, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(colors.surfaceSubtle, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = AppSpace.Space4),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = if (compact) AppFontSize.Caption else AppFontSize.Body,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 等宽分段选项胶囊组（支持 Soft / Filled 变体与按压微缩） */
@Composable
fun SegmentedChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    variant: ChipVariant = ChipVariant.Soft
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(AppRadius.Full)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val targetBg = when {
                selected && variant == ChipVariant.Filled -> primary
                selected && variant == ChipVariant.Soft -> primary.copy(alpha = if (colors.isDark) 0.24f else 0.12f)
                else -> colors.surfaceSubtle
            }
            val bgColor by animateColorAsState(
                targetValue = targetBg,
                animationSpec = tween(AppMotion.AnimFast),
                label = "segBg"
            )
            val borderColor = when {
                selected && variant == ChipVariant.Soft -> primary.copy(alpha = if (colors.isDark) 0.45f else 0.30f)
                selected -> primary
                else -> Color.Transparent
            }
            val fgColor = when {
                selected && variant == ChipVariant.Filled -> colors.textOnAccent
                selected && variant == ChipVariant.Soft -> primary
                else -> colors.textPrimary
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                    .clip(shape)
                    .background(bgColor, shape)
                    .then(
                        if (borderColor != Color.Transparent) {
                            Modifier.border(BorderStroke(1.dp, borderColor), shape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onSelect(index) }
                    .padding(horizontal = AppSpace.Space2),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = AppFontSize.Caption,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** 分组设置容器（useSheetSurface = true 时使用 tileBg + 16dp 圆角，外部页面使用纯白 UnifiedPanel） */
@Composable
fun SettingGroup(
    modifier: Modifier = Modifier,
    title: String = "",
    footer: String = "",
    useSheetSurface: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotEmpty()) {
            Text(
                text = title,
                fontSize = AppFontSize.Caption,
                fontWeight = FontWeight.SemiBold,
                color = colors.textTertiary,
                modifier = Modifier.padding(
                    start = AppSpace.Space1,
                    bottom = AppSpace.Space2
                )
            )
        }
        val cardBg = if (useSheetSurface) colors.tileBg else colors.surfaceCard
        val shape = RoundedCornerShape(if (useSheetSurface) AppRadius.Md else AppRadius.Lg)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cardBg, shape)
                .then(
                    if (colors.isDark && !useSheetSurface) {
                        Modifier.border(BorderStroke(0.5.dp, colors.hairline), shape)
                    } else {
                        Modifier
                    }
                )
                .padding(AppSpace.Space3),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space3),
            content = content
        )
        if (footer.isNotEmpty()) {
            Text(
                text = footer,
                fontSize = AppFontSize.Micro,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = AppSpace.Space1, top = AppSpace.Space1)
            )
        }
    }
}

/** 统一设置条目行（支持可选左侧线性图标、主标题 + 可选副说明 + 右侧值或箭头） */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    valueText: String = "",
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = onClick != null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val clickableMod = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        modifier.fillMaxWidth()
    }
    Row(
        modifier = clickableMod.padding(vertical = if (compact) 2.dp else AppSpace.Space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space3)
    ) {
        if (leadingIcon != null) {
            Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                leadingIcon()
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = AppFontSize.Body,
                fontWeight = FontWeight.Medium,
                letterSpacing = AppTracking.Body,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = AppFontSize.Caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (valueText.isNotEmpty()) {
            Text(
                text = valueText,
                fontSize = AppFontSize.Caption,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        } else if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textQuaternary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** 底部浮层键值展示面板（#F5F5F7 圆角卡 + 发丝线分隔 + 等宽数字右对齐） */
@Composable
fun SheetKvPanel(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    maxValueLines: Map<String, Int> = emptyMap()
) {
    val visible = rows.filter { it.second.isNotEmpty() }
    if (visible.isEmpty()) return
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(AppRadius.Md)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.tileBg, shape)
    ) {
        visible.forEachIndexed { idx, (k, v) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpace.Space3, vertical = AppSpace.Space3),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space3)
            ) {
                Text(
                    text = k,
                    fontSize = AppFontSize.Caption,
                    color = colors.textTertiary,
                    modifier = Modifier.width(52.dp)
                )
                Text(
                    text = v,
                    fontSize = AppFontSize.Caption,
                    fontWeight = FontWeight.Medium,
                    lineHeight = AppLineHeight.Caption,
                    color = colors.textPrimary,
                    textAlign = TextAlign.End,
                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                    maxLines = maxValueLines[k] ?: 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            if (idx < visible.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = colors.hairline)
            }
        }
    }
}

/** 统一半模态骨架（顶栏标题+圆形关闭钮 + 自适应滚动区 + 可选固定底栏，底色随 sheetBg 切换浅/深） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheetScaffold(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    scrollable: Boolean = true,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AppRadius.Lg, topEnd = AppRadius.Lg),
        containerColor = colors.sheetBg,
        contentColor = colors.textPrimary,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = AppSpace.Space2, bottom = AppSpace.Space1)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(AppRadius.Full))
                    .background(colors.lineStrong)
            )
        },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = AppSpace.Space4)
                .padding(bottom = AppSpace.Space4)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = AppFontSize.Headline,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = AppTracking.Headline,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = AppFontSize.Caption,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val closeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .glassPressBounce(closeInteraction, pressedScale = 0.90f)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                        .clickable(
                            interactionSource = closeInteraction,
                            indication = null,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "关闭",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpace.Space3))

            val bodyModifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)

            Column(
                modifier = bodyModifier,
                verticalArrangement = Arrangement.spacedBy(AppSpace.Space3),
                content = content
            )

            if (footer != null) {
                Spacer(modifier = Modifier.height(AppSpace.Space3))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                    content = footer
                )
            }
        }
    }
}

/** 四态提示条（Info / Success / Warning / Danger） */
@Composable
fun StatusBanner(
    kind: StatusKind,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String = "",
    onAction: (() -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val (bg, fg) = when (kind) {
        StatusKind.Info -> colors.infoBg to colors.info
        StatusKind.Success -> colors.successBg to colors.success
        StatusKind.Warning -> colors.warningBg to colors.warning
        StatusKind.Danger -> colors.dangerBg to colors.danger
    }
    val shape = RoundedCornerShape(AppRadius.Md)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(BorderStroke(1.dp, fg.copy(alpha = 0.25f)), shape)
            .padding(AppSpace.Space3),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Text(
                text = text,
                fontSize = AppFontSize.Caption,
                color = fg,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel.isNotEmpty() && onAction != null) {
                Text(
                    text = actionLabel,
                    fontSize = AppFontSize.Caption,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.Xs))
                        .clickable(onClick = onAction)
                        .padding(horizontal = AppSpace.Space2, vertical = AppSpace.Space1)
                )
            }
        }
        extraContent?.invoke(this)
    }
}

/** 轻量状态徽标（灰度校区胶囊、来源标识等） */
@Composable
fun StatusBadge(
    text: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(AppRadius.Full)
    ) {
        Text(
            text = text,
            fontSize = AppFontSize.Micro,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = AppSpace.Space2, vertical = 2.dp)
        )
    }
}

/** 统一空状态占位 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = ""
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpace.Space6, horizontal = AppSpace.Space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
    ) {
        Text(
            text = title,
            fontSize = AppFontSize.Body,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                fontSize = AppFontSize.Caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 脉冲骨架占位卡片 */
@Composable
fun SkeletonCard(modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val pulse = rememberInfiniteTransition(label = "skeletonPulse")
    val alpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    UnifiedPanel(modifier = modifier.alpha(alpha), padding = PaddingValues(AppSpace.Space4)) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(AppRadius.Xs))
                .background(colors.surfaceSubtle)
        )
        Spacer(modifier = Modifier.height(AppSpace.Space3))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(AppRadius.Sm))
                        .background(colors.surfaceSubtle)
                )
            }
        }
    }
}
