package com.yuruan.neuqassist.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.AppConfig
import com.yuruan.neuqassist.data.BuildingGroup
import com.yuruan.neuqassist.data.DateUtil
import com.yuruan.neuqassist.data.ProcessedClassroomData
import com.yuruan.neuqassist.data.QueryResult
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.LoadingRow
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.SourceNote
import com.yuruan.neuqassist.ui.WarnBanner
import com.yuruan.neuqassist.ui.components.AppleSegmentedControl
import com.yuruan.neuqassist.ui.components.CollapsingGlassTopBar
import com.yuruan.neuqassist.ui.components.EmptyState
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.GlassIconButton
import com.yuruan.neuqassist.ui.components.LiveStatusDot
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SkeletonCard
import com.yuruan.neuqassist.ui.components.StatusBadge
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.components.UnifiedPanel
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.AppTracking
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.LocalWallpaperActive

/**
 * 空教室查询页 —— Apple Liquid Glass 统一面板重构
 *
 *  - 顶部大标题 + LiveStatusDot，上滚时过渡为 CollapsingGlassTopBar；
 *  - 数据来源 / 日期(5列黑胶囊) / 时段(黑胶囊) / 查询操作收进同一个 UnifiedPanel + 1dp 发丝线；
 *  - 查询结果全部教学楼合并放入同一个 UnifiedPanel（消除多卡割裂），保留单栋/单层/全部折叠；
 *  - 4 列等宽教室瓷砖，点击继续触发 toast 提示。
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
    val wpActive = LocalWallpaperActive.current
    val scrollState = rememberScrollState()
    val thresholdPx = with(LocalDensity.current) { 44.dp.toPx() }
    val showCompactTopBar by remember { derivedStateOf { scrollState.value > thresholdPx } }

    val headerSubtitle = when {
        cloudSource -> "云端备用 · 免登录 · 每小时更新"
        sessionReady -> "实时查询 · 教务会话已就绪"
        else -> "实时查询 · 需先完成网页登录"
    }
    val selectedSlotLabel = if (slotIndex in AppConfig.TIME_SLOTS.indices) {
        AppConfig.TIME_SLOTS[slotIndex].label
    } else {
        "全天空闲"
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            PageHeader(
                title = "空教室",
                style = PageHeaderStyle.Large,
                subtitleContent = {
                    LiveStatusDot(
                        active = !cloudSource && sessionReady,
                        warning = !cloudSource && !sessionReady
                    )
                    Text(
                        text = headerSubtitle,
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.Medium,
                        color = if (wpActive) colors.wpChromeTextSecondary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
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
                    .fillMaxWidth()
                    .padding(horizontal = AppSpace.Space4),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                // ===== 统一查询条件纯白面板（4 个发丝线分区） =====
                UnifiedPanel {
                    // 1. 数据来源
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabelRow(
                            title = "数据来源",
                            meta = if (cloudSource) "备用镜像" else "教务主通道"
                        )
                        AppleSegmentedControl(
                            options = listOf("实时查询", "云端备用"),
                            selectedIndex = if (cloudSource) 1 else 0,
                            onSelect = { onCloudSourceChange(it == 1) }
                        )
                    }

                    HorizontalDivider(color = colors.hairline, thickness = 1.dp)

                    // 2. 日期（5 列等宽黑胶囊条）
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabelRow(
                            title = "日期",
                            meta = "近 5 天可查"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (i in 0 until AppConfig.TOTAL_DAYS) {
                                val (top, bot) = remember(i) { DateUtil.dayPillParts(i) }
                                val selected = dayOffset == i
                                val interactionSource = remember { MutableInteractionSource() }
                                val pillShape = RoundedCornerShape(AppRadius.Sm)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                                        .clip(pillShape)
                                        .background(
                                            if (selected) colors.pillSelectedBg else colors.surfaceSubtle,
                                            pillShape
                                        )
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) { onDayChange(i) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = top,
                                        fontSize = AppFontSize.Caption,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) colors.pillSelectedFg else colors.textSecondary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = bot,
                                        fontSize = AppFontSize.Micro,
                                        style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                        color = if (selected) {
                                            colors.pillSelectedFg.copy(alpha = 0.72f)
                                        } else {
                                            colors.textTertiary
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.hairline, thickness = 1.dp)

                    // 3. 时段（黑胶囊流式排列）
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabelRow(
                            title = "时段",
                            meta = selectedSlotLabel
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AppConfig.TIME_SLOTS.forEachIndexed { i, slot ->
                                BlackPillChip(
                                    text = slot.label,
                                    selected = slotIndex == i,
                                    onClick = { onSlotChange(i) }
                                )
                            }
                            BlackPillChip(
                                text = "全天空闲",
                                selected = slotIndex == AppConfig.TIME_SLOTS.size,
                                onClick = { onSlotChange(AppConfig.TIME_SLOTS.size) }
                            )
                        }
                    }

                    HorizontalDivider(color = colors.hairline, thickness = 1.dp)

                    // 4. 集成查询底栏
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppSpace.Space4, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryButton(
                            text = if (loading) "查询中…" else "查询空教室",
                            onClick = onQuery,
                            enabled = !loading,
                            fillMaxWidth = false,
                            modifier = Modifier.weight(1f)
                        )
                        GhostButton(
                            text = if (bulkBusy) "更新中…" else "缓存近 5 天",
                            onClick = onBulkUpdate,
                            enabled = !loading,
                            fillMaxWidth = false
                        )
                    }
                }

                if (!cloudSource && !sessionReady) {
                    StatusBanner(
                        kind = StatusKind.Warning,
                        text = "实时查询需要一次教务网页登录会话（默认通道无需账号密码）",
                        actionLabel = "去网页登录",
                        onAction = onGoLogin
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
                        actionLabel = if (needRelogin) "重新网页登录" else "",
                        onAction = if (needRelogin) onGoLogin else null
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

        CollapsingGlassTopBar(
            title = "空教室",
            visible = showCompactTopBar,
            backdrop = wallpaperBackdrop,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun SectionLabelRow(title: String, meta: String) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = AppFontSize.Caption,
            fontWeight = FontWeight.SemiBold,
            color = colors.textTertiary
        )
        Text(
            text = meta,
            fontSize = AppFontSize.Caption,
            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
            color = colors.textQuaternary
        )
    }
}

@Composable
private fun BlackPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AppRadius.Full)
    Box(
        modifier = Modifier
            .height(32.dp)
            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(
                if (selected) colors.pillSelectedBg else colors.surfaceSubtle,
                shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = AppFontSize.Caption,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
            color = if (selected) colors.pillSelectedFg else colors.textSecondary,
            maxLines = 1
        )
    }
}

/**
 * 空教室分区与楼层折叠纯函数助手（供界面与 JVM 单测共用）
 */
internal object ClassroomCollapseHelper {

    /** 构造多楼层教学楼的唯一楼层折叠键，避免不同楼同名楼层互串 */
    fun floorCollapseKey(building: String, floor: String): String = "$building|$floor"

    /** 切换单个键的折叠状态：已折叠则展开，未折叠则收起 */
    fun toggleKey(collapsed: Set<String>, key: String): Set<String> =
        if (key in collapsed) collapsed - key else collapsed + key

    /** 判断非空教学楼分组是否已全部折叠 */
    fun areAllBuildingsCollapsed(groups: List<BuildingGroup>, collapsed: Set<String>): Boolean =
        groups.isNotEmpty() && groups.all { it.building in collapsed }

    /** 一键全部收起 / 全部展开：已全收起则返回空集，否则返回全部楼栋名 */
    fun toggleAllBuildings(groups: List<BuildingGroup>, collapsed: Set<String>): Set<String> {
        if (groups.isEmpty()) return emptySet()
        return if (areAllBuildingsCollapsed(groups, collapsed)) {
            emptySet()
        } else {
            groups.map { it.building }.toSet()
        }
    }
}

/** 统一教学楼手风琴列表（合并为单一 UnifiedPanel + 发丝线分隔，保留单楼/单层/全部折叠） */
@Composable
private fun ResultView(
    result: QueryResult,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val primary = MaterialTheme.colorScheme.primary
    val actionColor = if (wpActive && primary == com.yuruan.neuqassist.ui.theme.PrimaryBlue) {
        colors.wpActionLink
    } else {
        primary
    }
    var collapsedBuildings by remember(result.dateStr, result.slotLabel) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var collapsedFloors by remember(result.dateStr, result.slotLabel) {
        mutableStateOf<Set<String>>(emptySet())
    }
    val allCollapsed = ClassroomCollapseHelper.areAllBuildingsCollapsed(result.groups, collapsedBuildings)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Text(
                text = "${DateUtil.dateToCn(result.dateStr)} · ${result.slotLabel} · 共 ${result.totalRooms} 间",
                fontSize = AppFontSize.Caption,
                fontWeight = if (wpActive) FontWeight.SemiBold else FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                color = if (wpActive) colors.wpChromeTextLabel else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (result.groups.size > 1) {
                Text(
                    text = if (allCollapsed) "全部展开" else "全部收起",
                    fontSize = AppFontSize.Caption,
                    fontWeight = FontWeight.SemiBold,
                    color = actionColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppRadius.Xs))
                        .clickable {
                            collapsedBuildings = ClassroomCollapseHelper.toggleAllBuildings(
                                result.groups,
                                collapsedBuildings
                            )
                        }
                        .padding(horizontal = AppSpace.Space2, vertical = 2.dp)
                )
            }
        }

        if (result.totalRooms == 0) {
            UnifiedPanel {
                EmptyState(
                    title = "该时段没有符合条件的空闲教室",
                    subtitle = "可尝试切换日期、时段或刷新数据重试"
                )
            }
        } else {
            UnifiedPanel {
                result.groups.forEachIndexed { idx, group ->
                    BuildingSection(
                        group = group,
                        collapsed = group.building in collapsedBuildings,
                        onToggleCollapse = {
                            collapsedBuildings = ClassroomCollapseHelper.toggleKey(collapsedBuildings, group.building)
                        },
                        collapsedFloors = collapsedFloors,
                        onToggleFloor = { floor ->
                            val fk = ClassroomCollapseHelper.floorCollapseKey(group.building, floor)
                            collapsedFloors = ClassroomCollapseHelper.toggleKey(collapsedFloors, fk)
                        },
                        onRoomClick = onRoomClick
                    )
                    if (idx < result.groups.lastIndex) {
                        HorizontalDivider(color = colors.hairline, thickness = 1.dp)
                    }
                }
            }
        }
    }
}

/** 统一手风琴内的单栋教学楼条目（保留单栋与楼层独立折叠能力） */
@Composable
private fun BuildingSection(
    group: BuildingGroup,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    collapsedFloors: Set<String>,
    onToggleFloor: (String) -> Unit,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        animationSpec = tween(AppMotion.AnimFast),
        label = "buildingArrow"
    )
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 54.dp)
                .clickable(onClick = onToggleCollapse)
                .padding(horizontal = AppSpace.Space4, vertical = AppSpace.Space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Text(
                text = group.building,
                fontSize = AppFontSize.Headline,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = AppTracking.Headline,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (collapsed) "${group.rooms.size} 间 · 已收起" else "${group.rooms.size} 间",
                fontSize = AppFontSize.Caption,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                color = colors.textTertiary,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = if (collapsed) "展开${group.building}" else "收起${group.building}",
                tint = colors.textQuaternary,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation)
            )
        }

        AnimatedVisibility(
            visible = !collapsed,
            enter = expandVertically(tween(AppMotion.AnimNormal)) + fadeIn(tween(AppMotion.AnimFast)),
            exit = shrinkVertically(tween(AppMotion.AnimNormal)) + fadeOut(tween(AppMotion.AnimFast))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppSpace.Space4, end = AppSpace.Space4, bottom = AppSpace.Space4),
                verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
            ) {
                if (group.floors.size > 1) {
                    group.floors.forEach { fg ->
                        val floorCollapsed = ClassroomCollapseHelper.floorCollapseKey(
                            group.building,
                            fg.floor
                        ) in collapsedFloors
                        val floorArrow by animateFloatAsState(
                            targetValue = if (floorCollapsed) -90f else 0f,
                            animationSpec = tween(AppMotion.AnimFast),
                            label = "floorArrow"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(AppRadius.Xs))
                                    .clickable { onToggleFloor(fg.floor) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                            ) {
                                Text(
                                    text = fg.floor,
                                    fontSize = AppFontSize.Caption,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                    color = colors.textTertiary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "${fg.rooms.size} 间",
                                    fontSize = AppFontSize.Micro,
                                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                    color = colors.textQuaternary
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = if (floorCollapsed) "展开${fg.floor}" else "收起${fg.floor}",
                                    tint = colors.textQuaternary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(floorArrow)
                                )
                            }
                            AnimatedVisibility(
                                visible = !floorCollapsed,
                                enter = expandVertically(tween(AppMotion.AnimNormal)) + fadeIn(tween(AppMotion.AnimFast)),
                                exit = shrinkVertically(tween(AppMotion.AnimNormal)) + fadeOut(tween(AppMotion.AnimFast))
                            ) {
                                RoomGrid4Col(fg.rooms, onRoomClick = onRoomClick)
                            }
                        }
                    }
                } else {
                    RoomGrid4Col(group.rooms, onRoomClick = onRoomClick)
                }
            }
        }
    }
}

/** 4 列等宽教室瓷砖网格（对齐样例 .room-grid；点击保持 toast 行为） */
@Composable
private fun RoomGrid4Col(
    rooms: List<ProcessedClassroomData>,
    onRoomClick: (ProcessedClassroomData) -> Unit
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val tileSurfaceBg = if (wpActive) colors.wpTileBg else colors.tileBg
    val shape = RoundedCornerShape(AppRadius.Sm)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        rooms.chunked(4).forEach { rowRooms ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowRooms.forEach { room ->
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                            .clip(shape)
                            .background(tileSurfaceBg, shape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onRoomClick(room) }
                            .padding(horizontal = 4.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = room.name,
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (room.capacity.isNotEmpty()) {
                            Text(
                                text = "${room.capacity} 座",
                                fontSize = AppFontSize.Micro,
                                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                color = colors.textTertiary,
                                maxLines = 1
                            )
                        }
                    }
                }
                repeat(4 - rowRooms.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
