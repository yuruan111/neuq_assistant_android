package com.yuruan.neuqassist.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.CourseBlockLayout
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.Personalize
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.data.layoutCourseBlocks
import com.yuruan.neuqassist.data.splitCoursePlace
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppTracking
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.LocalWallpaperActive
import com.yuruan.neuqassist.ui.theme.courseColorSpecAt
import com.yuruan.neuqassist.ui.theme.desaturateColor

/**
 * 周课表网格视图 —— 移植自 HarmonyOS 端 views/CourseGridView.ets
 *
 * 布局（对齐参考实现 neuq-classroom-app / shiguangschedule 的网格方向）：
 *   纵轴 = 节次（12 行，左侧固定节次栏显示序号与起止时间）
 *   横轴 = 星期（7 列，顶部表头显示星期 + 日期 + 休/班徽标）
 *   课程块：x 按天列定位、y 按起始节次定位，高度按跨度（连上的 1-2 节纵向跨行）
 *
 * 保留特性：今日高亮、休/班徽标、副列并排（同日时间重叠）
 * （Android 端不移植智感握姿换边与仿沉浸光感触摸光斑——前者依赖
 *  HarmonyOS DETECT_GESTURE 权限，后者为纯装饰性特效）
 *
 * 版权说明：网格结构参考开源项目 时光课程表 shiguangschedule（Apache-2.0），
 * 视觉风格参照 WakeUp课程表（饱和彩色课程块、白字、今日高亮）。
 */

private val SIDE_W = 34.dp      // 左侧节次栏宽度（收窄以增加每天课程列宽度）
private val HEADER_H = 50.dp    // 顶部星期表头高度（吸顶固定）
private val SLOT_MIN = 44.dp    // 节次行高下限
private val SLOT_MAX = 88.dp    // 节次行高上限

private val DAY_CHARS = listOf("一", "二", "三", "四", "五", "六", "日")

private fun formatHeaderDay(rawLabel: String): String {
    if (rawLabel.isEmpty()) return ""
    return if (rawLabel.endsWith("/1")) rawLabel else rawLabel.substringAfter('/', rawLabel)
}

/** 本周周六、周日均无课且开启自动折叠时，仅显示周一~周五（5 列） */
internal fun resolveVisibleDayCount(weekCourses: List<CourseItem>, autoHideWeekend: Boolean): Int {
    if (!autoHideWeekend) return 7
    val hasWeekendCourse = weekCourses.any { it.day == 6 || it.day == 7 }
    return if (hasWeekendCourse) 7 else 5
}

/** 将上课地点压缩为紧凑单串（例如 "@工学馆302" / "@科技楼S402"） */
internal fun formatCompactPlace(position: String): String {
    val place = splitCoursePlace(position)
    val b = place.building.trim()
    val r = place.room.trim()
    return when {
        b.isEmpty() && r.isEmpty() -> ""
        r.isEmpty() -> "@$b"
        b.isEmpty() -> "@$r"
        r.startsWith(b) -> "@$r"
        else -> "@$b$r"
    }
}

@Composable
fun CourseGridView(
    courses: List<CourseItem>,
    timeSlots: List<TimeSlot>,
    sideDateLabels: List<String>,
    monthLabel: String,
    todayIndex: Int,
    restFlags: List<Boolean>,
    workFlags: List<Boolean>,
    lineWeightSolid: Boolean,
    /** 课表文字大小档位键（个性化设置 → 课表显示；App 状态实时联动） */
    fontScaleKey: String,
    /** 课表卡片圆角（dp，2-16；个性化设置 → 课表显示） */
    cardRadiusDp: Int,
    onCourseClick: (CourseItem) -> Unit,
    onBlankDoubleTap: () -> Unit = {},
    modifier: Modifier = Modifier,
    rowHeightKey: String = Personalize.DEFAULT_ROW_HEIGHT,
    autoHideWeekend: Boolean = Personalize.DEFAULT_AUTO_HIDE_WEEKEND,
    hideTeacher: Boolean = Personalize.DEFAULT_HIDE_TEACHER,
    teacherOnlyMode: Boolean = false,
    cardStyle: String = Personalize.DEFAULT_CARD_STYLE,
    nowMinutes: Int = -1,
    isCurrentWeek: Boolean = false,
    isPastWeek: Boolean = false,
    bottomHintText: String = "",
    bottomAvoidPadding: Dp = 0.dp,
    availableHeight: Dp = 480.dp
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val isSolidCards = Personalize.normalizeCardStyle(cardStyle) == Personalize.CARD_STYLE_SOLID
    val slotCount = if (timeSlots.isEmpty()) 12 else timeSlots.size
    val dashLineColor = when {
        lineWeightSolid -> colors.gridDashSolid
        wpActive -> colors.wpGridLineNormal
        else -> colors.gridDashNormal
    }
    val layouts = layoutCourseBlocks(courses)
    val visibleDays = resolveVisibleDayCount(courses, autoHideWeekend)
    val accent = MaterialTheme.colorScheme.primary
    val todayColTint = accent.copy(
        alpha = if (colors.isDark) {
            if (wpActive) 0.12f else 0.08f
        } else {
            if (wpActive) 0.075f else 0.036f
        }
    )
    val currentOnBlankDoubleTap by rememberUpdatedState(onBlankDoubleTap)
    var eveningExpanded by remember(courses) { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val baseSlotH = Personalize.rowHeightDp(rowHeightKey).dp
        val containerH = if (maxHeight.value.isFinite()) maxHeight else availableHeight
        val canFoldQuick = slotCount > 8 && courses.none { it.endSection >= 9 }
        val estVisibleCount = if (canFoldQuick && !eveningExpanded) 8 else slotCount
        val estReserve = if (canFoldQuick && !eveningExpanded) 64.dp else 40.dp
        val usable = (containerH - HEADER_H - estReserve).coerceAtLeast(0.dp)
        val fitted = usable / estVisibleCount.coerceAtLeast(1)
        val slotH = maxOf(baseSlotH, fitted).coerceIn(SLOT_MIN, SLOT_MAX)

        val metrics = remember(timeSlots, courses, eveningExpanded, slotH) {
            buildGridRowMetrics(
                timeSlots = timeSlots,
                weekCourses = courses,
                eveningExpanded = eveningExpanded,
                slotHeightDp = slotH.value,
                gapHeightDp = 20f,
                foldRowHeightDp = 44f
            )
        }
        val courseStates = remember(courses, timeSlots, todayIndex, nowMinutes, isCurrentWeek, isPastWeek) {
            resolveCourseStates(
                courses = courses,
                timeSlots = timeSlots,
                todayDayIndex = todayIndex,
                nowMinutes = nowMinutes,
                isCurrentWeek = isCurrentWeek,
                isPastWeek = isPastWeek
            )
        }
        val timeline = remember(timeSlots, nowMinutes, metrics, isCurrentWeek, todayIndex) {
            if (isCurrentWeek && todayIndex in 0..6) {
                resolveTimelinePosition(timeSlots, nowMinutes, metrics)
            } else {
                null
            }
        }
        val gapAfterIndices = remember(metrics.breakGaps) {
            metrics.breakGaps.map { it.afterSlotIndex }.toSet()
        }
        val dayGridHeightDp = metrics.foldRowTopDp ?: metrics.totalHeightDp
        val density = LocalDensity.current.density

        Column(modifier = Modifier.fillMaxSize()) {
            // ===== 顶部星期表头（吸顶不随网格滚动；底部 1dp 发丝线，今天列顶部圆角淡底 + 品牌色日期胶囊） =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HEADER_H)
                    .background(if (wpActive) colors.wpSchedHeaderBg else Color.Transparent)
            ) {
                // 左上角：月份
                Box(
                    modifier = Modifier
                        .width(SIDE_W)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monthLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                        color = colors.textTertiary,
                        maxLines = 1
                    )
                }
                // 5/7 天列表头
                for (d in 0 until visibleDays) {
                    val isToday = d == todayIndex
                    val dayText = formatHeaderDay(sideDateLabels.getOrElse(d) { "" })
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = 1.dp,
                                end = 1.dp,
                                top = if (isToday) 4.dp else 0.dp
                            )
                            .clip(
                                if (isToday) {
                                    RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
                                } else {
                                    RoundedCornerShape(0.dp)
                                }
                            )
                            .background(if (isToday) todayColTint else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = DAY_CHARS[d],
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isToday) accent else colors.textSecondary
                                )
                                if (d < restFlags.size && restFlags[d]) {
                                    Text(
                                        text = " 休",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.badgeRest
                                    )
                                }
                                if (d < workFlags.size && workFlags[d]) {
                                    Text(
                                        text = " 班",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.badgeWork
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 24.dp)
                                    .height(19.dp)
                                    .clip(RoundedCornerShape(AppRadius.Full))
                                    .background(if (isToday) accent else Color.Transparent)
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                    color = if (isToday) colors.textOnAccent else colors.textTertiary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(if (wpActive) colors.wpSchedHeaderDivider else colors.hairline)
            )

            // ===== 可滚动网格区（节次栏 + 午休/晚饭分隔 + 晚课折叠 + 当前时间线 + 课程卡片） =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.totalHeightDp.dp)
                ) {
                    // 1. 底层：天列淡底 + 偶数节淡虚线 + 当前时间线（处于卡片下层，避免遮挡进行中卡片文字）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dayGridHeightDp.dp)
                    ) {
                        Spacer(modifier = Modifier.width(SIDE_W))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                for (d in 0 until visibleDays) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .padding(horizontal = 1.dp)
                                            .background(
                                                if (d == todayIndex) todayColTint
                                                else Color.Transparent
                                            )
                                    )
                                }
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 1.dp.toPx()
                                val vertLineColor = if (wpActive) {
                                    colors.wpGridColDivider
                                } else {
                                    colors.hairline.copy(alpha = 0.55f)
                                }
                                val colW = size.width / visibleDays
                                for (c in 1 until visibleDays) {
                                    val x = colW * c
                                    drawLine(
                                        color = vertLineColor,
                                        start = Offset(x, 0f),
                                        end = Offset(x, size.height),
                                        strokeWidth = strokePx
                                    )
                                }
                                for (i in 1 until metrics.visibleSlotCount step 2) {
                                    if (i < metrics.visibleSlotCount - 1 && i !in gapAfterIndices) {
                                        val y = (metrics.slotTopDp[i] + metrics.slotHeightDp).dp.toPx()
                                        drawLine(
                                            color = dashLineColor,
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = strokePx
                                        )
                                    }
                                }
                                if (timeline != null) {
                                    val yPx = timeline.yDp.dp.toPx().coerceIn(0f, size.height)
                                    drawLine(
                                        color = accent.copy(alpha = 0.18f),
                                        start = Offset(0f, yPx),
                                        end = Offset(size.width, yPx),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                            }
                        }
                    }

                    // 2. 左侧节次栏 + 实时分钟标签
                    Box(
                        modifier = Modifier
                            .width(SIDE_W)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(colors.hairline.copy(alpha = 0.6f))
                        )
                        for (i in 0 until metrics.visibleSlotCount) {
                            val isActiveSlot = timeline?.activeSlotIndex == i
                            val activeTimeText = if (isActiveSlot) timeline?.timeText else null
                            Box(
                                modifier = Modifier
                                    .offset(y = metrics.slotTopDp[i].dp)
                                    .fillMaxWidth()
                                    .height(slotH),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "${i + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                        color = if (isActiveSlot) accent else colors.textPrimary,
                                        maxLines = 1
                                    )
                                    if (activeTimeText != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(accent)
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = activeTimeText,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                                color = colors.textOnAccent,
                                                maxLines = 1,
                                                softWrap = false,
                                                lineHeight = 10.sp
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = timeSlots.getOrNull(i)?.startTime ?: "",
                                            fontSize = 9.sp,
                                            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                            color = colors.textQuaternary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        if (metrics.foldRowTopDp != null) {
                            Box(
                                modifier = Modifier
                                    .offset(y = metrics.foldRowTopDp.dp)
                                    .fillMaxWidth()
                                    .height(metrics.foldRowHeightDp.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "晚",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textTertiary
                                )
                            }
                        }

                        if (timeline != null && timeline.activeSlotIndex < 0) {
                            val tagTopDp = (timeline.yDp - 8f).coerceIn(
                                2f,
                                (dayGridHeightDp - 17f).coerceAtLeast(2f)
                            )
                            Box(
                                modifier = Modifier
                                    .offset(x = 2.dp, y = tagTopDp.dp)
                                    .width(30.dp)
                                    .height(15.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = timeline.timeText,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                    color = colors.textOnAccent,
                                    maxLines = 1,
                                    softWrap = false,
                                    lineHeight = 10.sp
                                )
                            }
                        }
                    }

                    // 3. 午休 / 晚饭长课间分隔行
                    for (gap in metrics.breakGaps) {
                        val breakDetail = if (gap.afterSlotIndex in 0 until timeSlots.size - 1) {
                            "${gap.label} · ${timeSlots[gap.afterSlotIndex].endTime} – ${timeSlots[gap.afterSlotIndex + 1].startTime}"
                        } else {
                            gap.label
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = gap.topDp.dp)
                                .height(gap.heightDp.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(colors.breakLine)
                            )
                            Text(
                                text = breakDetail,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                color = colors.textQuaternary,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(colors.breakLine)
                            )
                        }
                    }

                    // 4. 天列课程卡片 + 双击空白命中
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dayGridHeightDp.dp)
                    ) {
                        Spacer(modifier = Modifier.width(SIDE_W))
                        for (d in 0 until visibleDays) {
                            val dayLayouts = layouts.filter { it.columnIndex == d }
                            val latestDayLayouts by rememberUpdatedState(dayLayouts)
                            val latestMetrics by rememberUpdatedState(metrics)
                            var colWidthPx by remember { mutableIntStateOf(0) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 1.dp)
                                    .onSizeChanged { colWidthPx = it.width }
                                    .pointerInput(metrics, density) {
                                        detectTapGestures(
                                            onDoubleTap = { offset ->
                                                if (isBlankDoubleTapPoint(
                                                        xPx = offset.x,
                                                        yPx = offset.y,
                                                        colWidthPx = colWidthPx.toFloat(),
                                                        dayLayouts = latestDayLayouts,
                                                        metrics = latestMetrics,
                                                        density = density
                                                    )
                                                ) {
                                                    currentOnBlankDoubleTap()
                                                }
                                            }
                                        )
                                    }
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    for (layout in dayLayouts) {
                                        if (metrics.eveningFolded &&
                                            layout.course.startSection > metrics.visibleSlotCount
                                        ) {
                                            continue
                                        }
                                        val (topDp, heightDp) = resolveCourseVerticalBoundsDp(
                                            startSection = layout.course.startSection,
                                            endSection = layout.course.endSection,
                                            metrics = metrics
                                        )
                                        val leftFrac = layout.subColumnIndex.toFloat() / layout.subColumnCount
                                        val widthFrac = 1f / layout.subColumnCount
                                        val colW = maxWidth * widthFrac
                                        CourseBlock(
                                            layout = layout,
                                            fontScaleKey = fontScaleKey,
                                            cardRadiusDp = cardRadiusDp,
                                            hideTeacher = hideTeacher,
                                            teacherOnlyMode = teacherOnlyMode,
                                            cardStyle = cardStyle,
                                            stateInfo = courseStates[layout.course.id]
                                                ?: CourseStateInfo(CourseTimeState.UPCOMING),
                                            accent = accent,
                                            modifier = Modifier
                                                .offset(
                                                    x = maxWidth * leftFrac,
                                                    y = topDp.dp
                                                )
                                                .width(colW)
                                                .height(heightDp.dp),
                                            onClick = { onCourseClick(layout.course) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4.5. 当前时间今日列实线与发光圆点（位于课程块之上，不拦截触摸）
                    if (timeline != null && todayIndex in 0..6) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dayGridHeightDp.dp)
                        ) {
                            Spacer(modifier = Modifier.width(SIDE_W))
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                val yPx = timeline.yDp.dp.toPx().coerceIn(0f, size.height)
                                val haloStrokeColor = colors.textOnAccent.copy(alpha = 0.78f)
                                val ringStrokeColor = colors.textOnAccent.copy(alpha = 0.92f)
                                if (todayIndex in 0 until visibleDays) {
                                    val colW = size.width / visibleDays
                                    val todayLeft = colW * todayIndex
                                    if (isSolidCards) {
                                        drawLine(
                                            color = haloStrokeColor,
                                            start = Offset(todayLeft, yPx),
                                            end = Offset(todayLeft + colW, yPx),
                                            strokeWidth = 4.dp.toPx()
                                        )
                                    }
                                    drawLine(
                                        color = accent,
                                        start = Offset(todayLeft, yPx),
                                        end = Offset(todayLeft + colW, yPx),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                    drawCircle(
                                        color = accent.copy(alpha = if (isSolidCards) 0.28f else 0.25f),
                                        radius = if (isSolidCards) 7.5.dp.toPx() else 7.dp.toPx(),
                                        center = Offset(todayLeft, yPx)
                                    )
                                    if (isSolidCards) {
                                        drawCircle(
                                            color = ringStrokeColor,
                                            radius = 5.5.dp.toPx(),
                                            center = Offset(todayLeft, yPx)
                                        )
                                    }
                                    drawCircle(
                                        color = accent,
                                        radius = 4.dp.toPx(),
                                        center = Offset(todayLeft, yPx)
                                    )
                                } else {
                                    // 周末无课自动隐藏时，在右侧边缘绘出短实线与发光圆点保证时间指针可见
                                    val endX = size.width
                                    val startX = (endX - 12.dp.toPx()).coerceAtLeast(0f)
                                    val dotX = (endX - 5.dp.toPx()).coerceAtLeast(0f)
                                    if (isSolidCards) {
                                        drawLine(
                                            color = haloStrokeColor,
                                            start = Offset(startX, yPx),
                                            end = Offset(endX, yPx),
                                            strokeWidth = 4.dp.toPx()
                                        )
                                    }
                                    drawLine(
                                        color = accent,
                                        start = Offset(startX, yPx),
                                        end = Offset(endX, yPx),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                    drawCircle(
                                        color = accent.copy(alpha = if (isSolidCards) 0.28f else 0.25f),
                                        radius = if (isSolidCards) 7.5.dp.toPx() else 7.dp.toPx(),
                                        center = Offset(dotX, yPx)
                                    )
                                    if (isSolidCards) {
                                        drawCircle(
                                            color = ringStrokeColor,
                                            radius = 5.5.dp.toPx(),
                                            center = Offset(dotX, yPx)
                                        )
                                    }
                                    drawCircle(
                                        color = accent,
                                        radius = 4.dp.toPx(),
                                        center = Offset(dotX, yPx)
                                    )
                                }
                            }
                        }
                    }

                    // 5. 晚课 9-12 节折叠胶囊条
                    if (metrics.foldRowTopDp != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = metrics.foldRowTopDp.dp)
                                .height(metrics.foldRowHeightDp.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.width(SIDE_W))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(AppRadius.Sm))
                                        .background(if (wpActive) colors.wpTileBg else colors.foldPillBg)
                                        .clickable { eveningExpanded = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "${metrics.eveningFoldStartSection}–${metrics.eveningFoldEndSection} 节 · 本周无课",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                                            color = colors.textTertiary,
                                            maxLines = 1
                                        )
                                    Canvas(modifier = Modifier.size(10.dp)) {
                                        val path = Path().apply {
                                            moveTo(size.width * 0.15f, size.height * 0.32f)
                                            lineTo(size.width * 0.5f, size.height * 0.70f)
                                            lineTo(size.width * 0.85f, size.height * 0.32f)
                                        }
                                        drawPath(
                                            path = path,
                                            color = colors.textSecondary,
                                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (metrics.canFoldEvening && eveningExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "收起 ${metrics.eveningFoldStartSection}–${metrics.eveningFoldEndSection} 节",
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (wpActive) colors.wpTileBg else colors.foldPillBg)
                                .clickable { eveningExpanded = false }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                if (bottomHintText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = bottomHintText,
                        fontSize = 11.sp,
                        color = colors.textQuaternary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                if (bottomAvoidPadding > 0.dp) {
                    Spacer(modifier = Modifier.height(bottomAvoidPadding))
                }
            }
        }
    }
}

/** 单个课程块（支持柔和浅底/经典实色 + 已上完/进行中/下节状态视觉 + 浅深双套配色） */
@Composable
private fun CourseBlock(
    layout: CourseBlockLayout,
    fontScaleKey: String,
    cardRadiusDp: Int,
    hideTeacher: Boolean,
    teacherOnlyMode: Boolean,
    cardStyle: String,
    stateInfo: CourseStateInfo,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val course = layout.course
    val spec = courseColorSpecAt(course.colorIndex, darkTheme = colors.isDark)
    val isSolid = Personalize.normalizeCardStyle(cardStyle) == Personalize.CARD_STYLE_SOLID
    val isPast = stateInfo.state == CourseTimeState.PAST
    val isOngoing = stateInfo.state == CourseTimeState.ONGOING
    val isNext = stateInfo.state == CourseTimeState.NEXT

    val bgColor = when {
        isSolid && isPast -> colors.solidPastBg
        isSolid -> spec.solid.copy(alpha = 0.93f)
        isPast -> colors.pastBg
        isOngoing -> spec.ongoingBg
        else -> spec.bg
    }
    val barColor = if (isPast) colors.pastBar else spec.bar
    val fgColor = when {
        isSolid && isPast -> colors.textOnAccent.copy(alpha = 0.88f)
        isSolid -> colors.textOnAccent
        isPast -> colors.pastText
        else -> spec.text
    }
    val shape = RoundedCornerShape(cardRadiusDp.dp)
    val cardAlpha = when {
        isSolid -> 1f
        isPast -> if (colors.isDark) 0.72f else 0.92f
        else -> 1f
    }
    val ongoingBorderColor = if (isSolid) colors.textOnAccent.copy(alpha = 0.92f) else spec.bar.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .padding(2.5.dp)
            .alpha(cardAlpha)
            .then(
                when {
                    isOngoing && isSolid -> Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = accent.copy(alpha = 0.28f),
                        spotColor = accent.copy(alpha = 0.28f)
                    )
                    isOngoing -> Modifier.shadow(
                        elevation = 5.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = spec.bar.copy(alpha = 0.24f),
                        spotColor = spec.bar.copy(alpha = 0.24f)
                    )
                    isSolid && !isPast -> Modifier.shadow(
                        elevation = 3.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = colors.shadowPanel,
                        spotColor = colors.shadowPanel
                    )
                    else -> Modifier
                }
            )
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (isOngoing) Modifier.border(1.5.dp, ongoingBorderColor, shape) else Modifier
            )
            .clickable { onClick() }
    ) {
        if (isSolid && !isPast) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.solidCardTopHighlight)
            )
        }
        if (!isSolid) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(start = 3.dp, top = 6.dp, bottom = 6.dp)
                    .width(3.dp)
                    .clip(RoundedCornerShape(AppRadius.Full))
                    .background(barColor)
            )
        }

        if (isOngoing) {
            val pulse = rememberInfiniteTransition(label = "ongoingPulse")
            val haloAlpha by pulse.animateFloat(
                initialValue = 0.38f,
                targetValue = 0.14f,
                animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                label = "pulseHalo"
            )
            val dotColor = if (isSolid) colors.textOnAccent else spec.bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(11.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = haloAlpha))
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }

        if (hideTeacher && teacherOnlyMode) {
            val teacherText = course.teacher.trim()
            val hasTeacher = teacherText.isNotEmpty()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isSolid) 5.dp else 7.dp,
                        end = 4.dp,
                        top = 5.dp,
                        bottom = if (isOngoing) 7.dp else 5.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasTeacher) teacherText else "未填教师",
                    fontSize = Personalize.scaleCourseFont(
                        if (layout.span >= 2) 11.5f else 10f,
                        fontScaleKey
                    ).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor.copy(alpha = if (hasTeacher) 1f else 0.72f),
                    maxLines = if (layout.span >= 2) 3 else 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = Personalize.scaleCourseFont(13f, fontScaleKey).sp
                )
            }
        } else {
            val place = splitCoursePlace(course.position)
            val building = place.building.trim()
            val room = place.room.trim()
            val showPlace = layout.subColumnCount < 2 && (building.isNotEmpty() || room.isNotEmpty())
            val showTeacher = !hideTeacher && course.teacher.isNotEmpty() &&
                layout.span >= 2 && layout.subColumnCount < 2

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isSolid) 5.dp else 7.dp,
                        end = 4.dp,
                        top = 5.dp,
                        bottom = if (isOngoing) 7.dp else 5.dp
                    )
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isNext) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "下节",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textOnAccent,
                                maxLines = 1,
                                lineHeight = 10.sp
                            )
                        }
                    }
                    Text(
                        text = course.name,
                        fontSize = Personalize.scaleCourseFont(11.5f, fontScaleKey).sp,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        maxLines = if (layout.span >= 2 && layout.subColumnCount < 2) {
                            if (isNext) 3 else 4
                        } else if (layout.span >= 2) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = Personalize.scaleCourseFont(13.5f, fontScaleKey).sp
                    )
                    if (showPlace) {
                        if (room.isNotEmpty()) {
                            Text(
                                text = room,
                                fontSize = Personalize.scaleCourseFont(12.5f, fontScaleKey).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = Personalize.scaleCourseFont(14f, fontScaleKey).sp
                            )
                            if (building.isNotEmpty() && building != room && !room.startsWith(building)) {
                                Text(
                                    text = building,
                                    fontSize = Personalize.scaleCourseFont(9.5f, fontScaleKey).sp,
                                    color = fgColor.copy(alpha = if (isSolid) 0.90f else 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = Personalize.scaleCourseFont(11f, fontScaleKey).sp
                                )
                            }
                        } else if (building.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_location_pin),
                                    contentDescription = null,
                                    tint = fgColor,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = building,
                                    fontSize = Personalize.scaleCourseFont(10.5f, fontScaleKey).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (showTeacher) {
                    Text(
                        text = course.teacher,
                        fontSize = Personalize.scaleCourseFont(9.5f, fontScaleKey).sp,
                        color = fgColor.copy(alpha = if (isSolid) 0.90f else 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = Personalize.scaleCourseFont(11f, fontScaleKey).sp
                    )
                }
            }
        }

        if (isOngoing) {
            val trackColor = if (isSolid) colors.textOnAccent.copy(alpha = 0.28f) else spec.bar.copy(alpha = 0.22f)
            val fillColor = if (isSolid) colors.textOnAccent else spec.bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = if (isSolid) 0.dp else 3.5.dp)
                    .height(3.dp)
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(stateInfo.progress.coerceIn(0.03f, 1f))
                        .background(
                            fillColor,
                            RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)
                        )
                )
            }
        }
    }
}
