package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.AppConfig
import com.yuruan.neuqassist.data.BuildingGroup
import com.yuruan.neuqassist.data.DateUtil
import com.yuruan.neuqassist.data.ProcessedClassroomData
import com.yuruan.neuqassist.data.QueryResult
import com.yuruan.neuqassist.ui.Chip
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.LoadingRow
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.SourceNote
import com.yuruan.neuqassist.ui.WarnBanner
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.EmptyState
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.GlassIconButton
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SkeletonCard
import com.yuruan.neuqassist.ui.components.StatusBadge
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors

/**
 * 空教室查询页 —— 移植自 HarmonyOS 端 pages/Index.ets
 *
 * 视觉规范：
 *  - PageHeader(Large) + 玻璃高级设置图标钮；
 *  - 数据来源 / 日期 / 时段收进 AppGlassCard，选中态严格保留 ChipVariant.Filled（实心品牌底+白字）；
 *  - 加载态带脉冲 SkeletonCard，教学楼结果分组采用 AppGlassCard + 语义校区徽标；
 *  - 点击房间保持原有 toast 提示行为。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyClassroomScreen(
    cloudSource: Boolean,
    onCloudSourceChange: (Boolean) -> Unit,
    sessionReady: Boolean,
    onGoLogin: () -> Unit,
    dayOffset: Int,
    onDayChange: (Int) -> Unit,
    slotIndex: Int,
    onSlotChange: (Int) -> Unit,
    loading: Boolean,
    progressText: String,
    errorMsg: String,
    result: QueryResult?,
    cacheInfoText: String,
    sourceText: String,
    warningText: String,
    bulkBusy: Boolean,
    cooldownLeft: Int,
    onCancelCooldown: () -> Unit,
    onQuery: () -> Unit,
    onBulkUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    onRoomClick: (ProcessedClassroomData) -> Unit = {},
    wallpaperBackdrop: LiquidGlassBackdrop? = null,
    bottomAvoidPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val headerSubtitle = when {
        cloudSource -> "备用通道 · 云端数据（免登录，每小时更新）"
        sessionReady -> "主通道 · 实时查询 · 网页会话已就绪"
        else -> "主通道 · 实时查询 · 需先完成网页登录"
    }
    val headerSubtitleColor = when {
        cloudSource -> colors.textSecondary
        sessionReady -> colors.success
        else -> colors.warning
    }

    Column(modifier = modifier.fillMaxSize()) {
        PageHeader(
            title = "空教室查询",
            subtitle = headerSubtitle,
            subtitleColor = headerSubtitleColor,
            style = PageHeaderStyle.Large,
            trailing = {
                GlassIconButton(
                    onClick = onOpenSettings,
                    backdrop = wallpaperBackdrop
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_xq_settings),
                        contentDescription = "高级设置",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
        ) {
            // ===== 查询条件玻璃卡（筛选选中态严格保留 ChipVariant.Filled） =====
            AppGlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                        Text(
                            text = "数据来源",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Chip(
                                item = "实时查询（需登录）",
                                selected = !cloudSource,
                                onClick = { onCloudSourceChange(false) },
                                variant = ChipVariant.Filled
                            )
                            Chip(
                                item = "云端数据（备用通道）",
                                selected = cloudSource,
                                onClick = { onCloudSourceChange(true) },
                                variant = ChipVariant.Filled
                            )
                        }
                        Text(
                            text = "实时查询为主通道；云端数据为备用（免登录，每小时更新）",
                            fontSize = AppFontSize.Micro,
                            color = colors.textTertiary
                        )
                    }

                    HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                        Text(
                            text = "日期",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                            items(AppConfig.TOTAL_DAYS) { i ->
                                Chip(
                                    item = DateUtil.dayLabel(i),
                                    selected = dayOffset == i,
                                    onClick = { onDayChange(i) },
                                    variant = ChipVariant.Filled
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                        Text(
                            text = "时段",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                            verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
                        ) {
                            AppConfig.TIME_SLOTS.forEachIndexed { i, slot ->
                                Chip(
                                    item = slot.label,
                                    selected = slotIndex == i,
                                    onClick = { onSlotChange(i) },
                                    variant = ChipVariant.Filled
                                )
                            }
                            Chip(
                                item = "全天空闲",
                                selected = slotIndex == AppConfig.TIME_SLOTS.size,
                                onClick = { onSlotChange(AppConfig.TIME_SLOTS.size) },
                                variant = ChipVariant.Filled
                            )
                        }
                    }
                }
            }

            if (!cloudSource && !sessionReady) {
                StatusBanner(
                    kind = StatusKind.Warning,
                    text = "实时查询需要一次教务网页登录会话（默认通道无需账号密码）",
                    extraContent = {
                        GhostButton(
                            text = "去网页登录",
                            onClick = onGoLogin,
                            compact = true
                        )
                    }
                )
            }

            if (cooldownLeft > 0) {
                StatusBanner(
                    kind = StatusKind.Warning,
                    text = "WebVPN 登录限流冷却：${cooldownLeft}s",
                    actionLabel = "取消等待",
                    onAction = onCancelCooldown
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                PrimaryButton(
                    text = if (loading) "查询中..." else "查询",
                    onClick = onQuery,
                    enabled = !loading
                )
                GhostButton(
                    text = if (bulkBusy) "更新中..." else "一键更新近 5 天（保存本地）",
                    onClick = onBulkUpdate,
                    enabled = !loading
                )
            }

            if (loading) {
                LoadingRow(
                    text = if (progressText.isEmpty()) "正在获取数据" else progressText
                )
                SkeletonCard()
                SkeletonCard()
            }

            if (errorMsg.isNotEmpty()) {
                val needRelogin = !cloudSource && (
                    errorMsg.contains("登录") ||
                        errorMsg.contains("失效") ||
                        errorMsg.contains("过期") ||
                        errorMsg.contains("异常响应")
                    )
                StatusBanner(
                    kind = StatusKind.Danger,
                    text = "查询失败：$errorMsg",
                    extraContent = if (needRelogin) {
                        {
                            GhostButton(
                                text = "重新网页登录",
                                onClick = onGoLogin,
                                compact = true
                            )
                        }
                    } else {
                        null
                    }
                )
            }

            if (cacheInfoText.isNotEmpty()) {
                SourceNote(text = cacheInfoText)
            }
            if (sourceText.isNotEmpty()) {
                SourceNote(text = sourceText)
            }
            if (warningText.isNotEmpty()) {
                WarnBanner(text = warningText)
            }

            result?.let { r ->
                ResultView(r, onRoomClick = onRoomClick)
            }

            HelpText(
                text = "数据来自教务系统实时查询，仅供参考；因节假日调休教务系统未更新时，" +
                    "查询结果可能不正常。请以教务系统实际查询结果为准。",
                modifier = Modifier.padding(top = AppSpace.Space1, bottom = AppSpace.Space6 + bottomAvoidPadding)
            )
        }
    }
}

/** 结果展示（对应原端 resultView + RoomGrid） */
@Composable
private fun ResultView(
    result: QueryResult,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)) {
        Text(
            text = "${DateUtil.dateToCn(result.dateStr)} · ${result.slotLabel} · 共 ${result.totalRooms} 间",
            fontSize = AppFontSize.Caption,
            fontWeight = FontWeight.Medium,
            color = colors.textSecondary
        )

        if (result.totalRooms == 0) {
            AppGlassCard {
                EmptyState(
                    title = "该时段没有符合条件的空闲教室",
                    subtitle = "可尝试切换日期、时段或刷新数据重试"
                )
            }
        }

        result.groups.forEach { group ->
            BuildingCard(group, onRoomClick = onRoomClick)
        }
    }
}

/** 单栋教学楼玻璃卡片 */
@Composable
private fun BuildingCard(
    group: BuildingGroup,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    AppGlassCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Text(
                text = group.building,
                fontSize = AppFontSize.Headline,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (group.campus.isNotEmpty()) {
                val isSouth = group.campus == "南校区"
                StatusBadge(
                    text = group.campus,
                    bgColor = if (isSouth) colors.campusSouthBg else colors.campusMainBg,
                    textColor = if (isSouth) colors.campusSouthText else colors.campusMainText
                )
            }
            Text(
                text = "${group.rooms.size} 间",
                fontSize = AppFontSize.Caption,
                color = colors.textTertiary
            )
        }

        Spacer(modifier = Modifier.height(AppSpace.Space2))

        // 楼内多楼层 → 按楼层分节；单楼层（或全为不可判定）→ 平铺
        if (group.floors.size > 1) {
            group.floors.forEach { fg ->
                Text(
                    text = fg.floor,
                    fontSize = AppFontSize.Caption,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = AppSpace.Space1)
                )
                RoomGrid(fg.rooms, onRoomClick = onRoomClick)
                Spacer(modifier = Modifier.height(AppSpace.Space2))
            }
        } else {
            RoomGrid(group.rooms, onRoomClick = onRoomClick)
        }
    }
}

/** 房间卡片网格（点击保持 toast 行为；A7 再决定是否改半模态） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomGrid(
    rooms: List<ProcessedClassroomData>,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(AppRadius.Xs)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        rooms.forEach { room ->
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                    .clip(shape)
                    .background(colors.surfaceSubtle, shape)
                    .border(BorderStroke(1.dp, colors.lineSubtle), shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onRoomClick(room) }
                    .padding(horizontal = AppSpace.Space3, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = room.name,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                if (room.capacity.isNotEmpty()) {
                    Text(
                        text = "容量 ${room.capacity}",
                        fontSize = AppFontSize.Micro,
                        color = colors.textTertiary
                    )
                }
            }
        }
    }
}
