package com.yuruan.neuqassist.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors

enum class StatusKind { Info, Success, Warning, Danger }

enum class PageHeaderStyle { Large, Compact }

/**
 * 滚动区轻玻璃卡片容器（不创建 AGSL Shader，直接依托底层已模糊壁纸透出玻璃感，随浅/深模式切换）。
 */
@Composable
fun AppGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = AppRadius.Md,
    padding: PaddingValues = PaddingValues(AppSpace.Space3),
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bg = backgroundColor ?: colors.surfaceGlass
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
            elevation = 6.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.shadowPanel,
            spotColor = colors.shadowPanel
        )
        .clip(shape)
        .background(bg, shape)
        .border(BorderStroke(1.dp, colors.borderGlass), shape)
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

/** 统一页头：支持 Large（首页 Tab）与 Compact（二级全屏页） */
@Composable
fun PageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    subtitleColor: Color? = null,
    style: PageHeaderStyle = PageHeaderStyle.Large,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val resolvedSubColor = subtitleColor ?: colors.textSecondary
    if (style == PageHeaderStyle.Large) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = AppSpace.Space5,
                    end = AppSpace.Space4,
                    top = AppSpace.Space3,
                    bottom = AppSpace.Space3
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = AppFontSize.Display,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(AppSpace.Space1))
                    Text(
                        text = subtitle,
                        fontSize = AppFontSize.Caption,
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
            HorizontalDivider(thickness = 1.dp, color = colors.lineSubtle)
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
        blurRadius = 12.dp,
        tint = colors.glassButtonTint,
        refractionStrength = 10.dp,
        shadowElevation = 6.dp,
        pressable = true,
        onClick = onClick,
        modifier = modifier.size(size),
        content = content
    )
}

/** 幽灵次级按钮（圆角 22dp + 按压微缩 + 深浅适配禁用态） */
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
    val shape = RoundedCornerShape(AppRadius.Lg)
    val fg = when {
        !enabled -> colors.textTertiary
        textColor != null -> textColor
        else -> colors.textPrimary
    }
    Box(
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .height(if (compact) 36.dp else 40.dp)
            .glassPressBounce(interactionSource, enabled = enabled, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(colors.surfaceSubtle, shape)
            .border(BorderStroke(1.dp, colors.lineStrong), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = AppSpace.Space3),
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
    val shape = RoundedCornerShape(AppRadius.Lg)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val targetBg = when {
                selected && variant == ChipVariant.Filled -> primary
                selected && variant == ChipVariant.Soft -> primary.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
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
                else -> colors.lineSubtle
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
                    .border(BorderStroke(1.dp, borderColor), shape)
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

/** 分组设置容器（可选标题 + 圆角玻璃底卡） */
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
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(
                    start = AppSpace.Space1,
                    bottom = AppSpace.Space2
                )
            )
        }
        val cardBg = if (useSheetSurface) colors.surfaceCard else colors.surfaceGlass
        val shape = RoundedCornerShape(AppRadius.Md)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cardBg, shape)
                .border(
                    BorderStroke(1.dp, if (useSheetSurface) colors.lineSubtle else colors.borderGlass),
                    shape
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

/** 统一设置条目行（主标题 + 可选副说明 + 右侧自定义控件或箭头） */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = onClick != null,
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
        modifier = clickableMod.padding(vertical = AppSpace.Space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = AppFontSize.Body,
                color = colors.textPrimary
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = AppFontSize.Micro,
                    color = colors.textTertiary
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp)
            )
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
                    .width(36.dp)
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
                        .size(32.dp)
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
    val shape = RoundedCornerShape(AppRadius.Sm)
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

/** 轻量状态徽标（校区徽标、来源标识等） */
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
        shape = RoundedCornerShape(AppRadius.Xs)
    ) {
        Text(
            text = text,
            fontSize = AppFontSize.Micro,
            fontWeight = FontWeight.SemiBold,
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
    AppGlassCard(modifier = modifier.alpha(alpha)) {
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
