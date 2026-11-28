package com.yuruan.neuqassist.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors

/** 选项胶囊样式变体：Soft 为淡底品牌字，Filled 为实心品牌底白字（空教室主筛选专用） */
enum class ChipVariant { Soft, Filled }

/** 玻璃卡片容器 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(AppSpace.Space3),
    content: @Composable () -> Unit
) {
    AppGlassCard(modifier = modifier, padding = padding) { content() }
}

/** 区块小标题 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontSize = AppFontSize.Caption,
        color = colors.textSecondary,
        modifier = modifier
    )
}

/** 主按钮（圆角 22dp + 按压微缩 + 主题色底） */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    fillMaxWidth: Boolean = true
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AppRadius.Lg)
    val bgColor = if (enabled) primary else colors.surfaceSubtle
    val fgColor = if (enabled) colors.textOnAccent else colors.textTertiary

    Box(
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .height(if (compact) 36.dp else 44.dp)
            .glassPressBounce(interactionSource, enabled = enabled, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(bgColor, shape)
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
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 统一浅/深色 Switch 配色 */
@Composable
fun appSwitchColors(): androidx.compose.material3.SwitchColors {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    return androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = colors.textOnAccent,
        checkedTrackColor = primary,
        uncheckedThumbColor = colors.textSecondary,
        uncheckedTrackColor = colors.surfaceSubtle,
        uncheckedBorderColor = colors.lineStrong
    )
}

/** 次级按钮（委托 GhostButton 实现浅/深适配） */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GhostButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled
    )
}

/** 文字入口按钮 */
@Composable
fun TextLinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Text(
            text = text,
            fontSize = AppFontSize.Caption,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** 加载指示行 */
@Composable
fun LoadingRow(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.width(20.dp).height(20.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp
        )
        Spacer(modifier = Modifier.width(AppSpace.Space2))
        Text(text = text, fontSize = AppFontSize.Caption, color = colors.textSecondary)
    }
}

/** 错误提示条 */
@Composable
fun ErrorBanner(text: String, modifier: Modifier = Modifier) {
    StatusBanner(
        kind = StatusKind.Danger,
        text = "查询失败：$text",
        modifier = modifier
    )
}

/** 警示提示条 */
@Composable
fun WarnBanner(text: String, modifier: Modifier = Modifier) {
    StatusBanner(
        kind = StatusKind.Warning,
        text = "⚠ $text",
        modifier = modifier
    )
}

/** 来源标注 */
@Composable
fun SourceNote(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontSize = AppFontSize.Caption,
        color = colors.textTertiary,
        modifier = modifier.fillMaxWidth()
    )
}

/** 可横向滚动或自动换行的选项芯片行 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    wrap: Boolean = false,
    variant: ChipVariant = ChipVariant.Soft
) {
    if (wrap) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            items.forEachIndexed { i, item ->
                Chip(
                    item = item,
                    selected = i == selectedIndex,
                    onClick = { onSelect(i) },
                    variant = variant
                )
            }
        }
    } else {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            items(items.size) { i ->
                Chip(
                    item = items[i],
                    selected = i == selectedIndex,
                    onClick = { onSelect(i) },
                    variant = variant
                )
            }
        }
    }
}

/** 单个选项胶囊（支持 Soft 淡底 / Filled 实底两种风格） */
@Composable
fun Chip(
    item: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ChipVariant = ChipVariant.Soft
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AppRadius.Lg)

    val targetBg = when {
        selected && variant == ChipVariant.Filled -> primary
        selected && variant == ChipVariant.Soft -> primary.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
        variant == ChipVariant.Filled -> colors.surfaceCard
        else -> colors.surfaceSubtle
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(AppMotion.AnimFast),
        label = "chipBg"
    )
    val borderStroke = when {
        selected && variant == ChipVariant.Filled -> null
        selected && variant == ChipVariant.Soft -> BorderStroke(
            1.dp,
            primary.copy(alpha = if (colors.isDark) 0.45f else 0.30f)
        )
        variant == ChipVariant.Filled -> BorderStroke(1.dp, colors.lineStrong)
        else -> BorderStroke(1.dp, colors.lineSubtle)
    }
    val textColor = when {
        selected && variant == ChipVariant.Filled -> colors.textOnAccent
        selected && variant == ChipVariant.Soft -> primary
        else -> colors.textPrimary
    }

    Box(
        modifier = modifier
            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(bgColor, shape)
            .then(if (borderStroke != null) Modifier.border(borderStroke, shape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = AppSpace.Space3, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = item,
            fontSize = AppFontSize.Caption,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            maxLines = 1
        )
    }
}

/** 输入框（统一浅/深色边框与占位文字颜色） */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    singleLine: Boolean = true
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, fontSize = AppFontSize.Caption, color = colors.textTertiary) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation('*')
        } else {
            VisualTransformation.None
        },
        textStyle = TextStyle(fontSize = AppFontSize.Body, color = colors.textPrimary),
        shape = RoundedCornerShape(AppRadius.Sm),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedContainerColor = colors.surfaceSubtle,
            unfocusedContainerColor = colors.surfaceSubtle,
            focusedBorderColor = primary,
            unfocusedBorderColor = colors.lineStrong,
            cursorColor = primary
        )
    )
}

/** 空状态提示 */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier.fillMaxWidth().padding(AppSpace.Space6),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, fontSize = AppFontSize.Body, color = colors.textSecondary)
    }
}

/** 说明文字 */
@Composable
fun HelpText(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontSize = AppFontSize.Micro,
        color = colors.textTertiary,
        modifier = modifier.fillMaxWidth()
    )
}

/** 加粗标题行 */
@Composable
fun BoldTitle(text: String, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontSize = AppFontSize.Headline,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary,
        modifier = modifier
    )
}
