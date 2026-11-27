package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.Personalize
import com.yuruan.neuqassist.data.ScheduleViewUtil
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.data.WeekHolidayFlags
import com.yuruan.neuqassist.data.filterCoursesByWeek
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.LiquidGlassSurface
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.CoursePalette
import com.yuruan.neuqassist.ui.theme.Dimens
import com.yuruan.neuqassist.ui.theme.GlassBorderBottomRight
import com.yuruan.neuqassist.ui.theme.GlassBorderMid
import com.yuruan.neuqassist.ui.theme.GlassBorderTopLeft
import com.yuruan.neuqassist.ui.theme.SchedulePanelBg
import com.yuruan.neuqassist.ui.theme.SchedulePanelShadow
import com.yuruan.neuqassist.ui.theme.ScheduleTextPrimary
import com.yuruan.neuqassist.ui.theme.ScheduleTextSecondary
import com.yuruan.neuqassist.ui.theme.ScheduleTextTertiary
import com.yuruan.neuqassist.ui.theme.SurfaceGrey
import com.yuruan.neuqassist.ui.theme.SurfaceLight
import com.yuruan.neuqassist.ui.theme.TextPrimary
import com.yuruan.neuqassist.ui.theme.TextSecondary
import com.yuruan.neuqassist.ui.theme.TextTertiary
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * 课表查询页 —— 移植自 HarmonyOS 端 views/ScheduleView.ets
 *
 * 右上角「⋯」入口 → 调整面板（对应原端 AdjustPanel 半模态）：
 *   五宫格：导入课表 / 上课时间 / 学期起点 / 课程管理 / 常见问题
 *
 * 版权说明：周网格布局参考开源项目 时光课程表 shiguangschedule（Apache-2.0）。
 */
@Composable
fun ScheduleScreen(
    currentWeek: Int,
    realWeek: Int,
    headDateText: String,
    termStartDateKey: String,
    termStartDate: Date,
    timeSlots: List<TimeSlot>,
    courses: List<CourseItem>,
    todayDayIndex: Int,
    holidayVersion: Int,
    weekHolidayFlags: (Int) -> WeekHolidayFlags,
    /** 课表网格线是否加重（由「小秦帮 → 个性化设置」控制，持久化） */
    lineWeightSolid: Boolean,
    /** 课表文字大小档位键（个性化设置实时联动） */
    fontScaleKey: String,
    /** 课表卡片风格（'soft' 柔和浅底 / 'solid' 经典实色） */
    cardStyle: String = Personalize.DEFAULT_CARD_STYLE,
    /** 课表卡片圆角（dp，2-16，个性化设置实时联动） */
    cardRadiusDp: Int,
    /** 课表节次行高档位键（个性化设置实时联动） */
    rowHeightKey: String,
    /** 周末无课时自动隐藏周六/周日列 */
    autoHideWeekend: Boolean,
    /** 隐藏课程卡片教师姓名 */
    hideTeacher: Boolean,
    /** 切周触感反馈开关由调用方注入；此处仅回调 */
    onSwitchWeek: (Int) -> Unit,
    onSelectWeek: (Int) -> Unit,
    onOpenAdjust: () -> Unit,
    onCourseClick: (CourseItem) -> Unit,
    onQuickJumpEmpty: () -> Unit,
    wallpaperBackdrop: LiquidGlassBackdrop? = null,
    bottomAvoidPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    var teacherOnlyMode by remember { mutableStateOf(false) }
    LaunchedEffect(hideTeacher) {
        if (!hideTeacher) teacherOnlyMode = false
    }

    // 整分钟计时器（仅课表页处于前台 RESUMED 时运行，切后台或离页即停）
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var clockSnapshot by remember { mutableStateOf(currentClockSnapshot()) }
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        while (true) {
            clockSnapshot = currentClockSnapshot()
            val nowMs = System.currentTimeMillis()
            val waitMs = (60_000L - (nowMs % 60_000L)) + 50L
            delay(waitMs)
        }
    }
    val liveNowMinutes = clockSnapshot.first
    val liveTodayDayIndex = clockSnapshot.second

    val maxWeek = ScheduleViewUtil.MAX_WEEK
    val pagerState = rememberPagerState(
        initialPage = ScheduleViewUtil.weekToPage(currentWeek, maxWeek),
        pageCount = { maxWeek }
    )
    val coroutineScope = rememberCoroutineScope()
    val latestCurrentWeek by rememberUpdatedState(currentWeek)
    val latestOnSelectWeek by rememberUpdatedState(onSelectWeek)

    // 仅记录真实用户拖拽意图，避免按钮连点触发 animateScrollToPage 取消时误回写旧页
    var userDragged by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                userDragged = true
            }
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPage }
            .distinctUntilChanged()
            .collect { (scrolling, page) ->
                if (!scrolling && userDragged) {
                    userDragged = false
                    val newWeek = ScheduleViewUtil.pageToWeek(page, maxWeek)
                    if (newWeek != latestCurrentWeek) {
                        latestOnSelectWeek(newWeek)
                    }
                }
            }
    }

    val targetPage = ScheduleViewUtil.weekToPage(currentWeek, maxWeek)
    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val jumpBackToRealWeek: () -> Unit = {
        if (currentWeek != realWeek) {
            onQuickJumpEmpty()
        } else {
            val realPage = ScheduleViewUtil.weekToPage(realWeek, maxWeek)
            if (pagerState.currentPage != realPage) {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(realPage)
                }
            }
        }
    }
    val displayWeek = ScheduleViewUtil.pageToWeek(pagerState.currentPage, maxWeek)

    // 根布局透明：全局背景（自定义/内置图 + 保护层）由 MainActivity 统一渲染后透出
    val primary = MaterialTheme.colorScheme.primary
    val headerParts = remember(headDateText) { headDateText.split(" ", limit = 2) }
    val panelShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // ===== 课表顶栏：大日期+周几 + 第X周/回到本周/看教师胶囊 + 液态玻璃切周与调整胶囊 =====
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 14.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ScheduleTextPrimary
                        )
                    ) {
                        append(headerParts.getOrElse(0) { headDateText })
                    }
                    val weekdayPart = headerParts.getOrNull(1)
                    if (!weekdayPart.isNullOrEmpty()) {
                        append("  ")
                        withStyle(
                            SpanStyle(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ScheduleTextSecondary
                            )
                        ) {
                            append(weekdayPart)
                        }
                    }
                },
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 第 X 周胶囊
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(primary.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "第${displayWeek}周",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary,
                            maxLines = 1
                        )
                    }

                    // 非本周时显示液态玻璃「回到本周」胶囊（仅采样底层 wallpaperBackdrop）
                    if (displayWeek != realWeek) {
                        LiquidGlassSurface(
                            backdrop = wallpaperBackdrop,
                            shape = RoundedCornerShape(15.dp),
                            cornerRadius = 15.dp,
                            blurRadius = 12.dp,
                            tint = Color.White.copy(alpha = 0.36f),
                            refractionStrength = 8.dp,
                            shadowElevation = 4.dp,
                            pressable = true,
                            onClick = jumpBackToRealWeek,
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = "回到本周",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 11.dp)
                            )
                        }
                    }

                    // 隐藏教师姓名时保留「看教师 / 看课程」快捷切换胶囊
                    if (hideTeacher) {
                        if (teacherOnlyMode) {
                            val activeInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .glassPressBounce(activeInteraction)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(primary)
                                    .clickable(
                                        interactionSource = activeInteraction,
                                        indication = null
                                    ) { teacherOnlyMode = false }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "看课程",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        } else {
                            LiquidGlassSurface(
                                backdrop = wallpaperBackdrop,
                                shape = RoundedCornerShape(15.dp),
                                cornerRadius = 15.dp,
                                blurRadius = 12.dp,
                                tint = Color.White.copy(alpha = 0.36f),
                                refractionStrength = 8.dp,
                                shadowElevation = 4.dp,
                                pressable = true,
                                onClick = { teacherOnlyMode = true },
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = "看教师",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 11.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 右侧：液态玻璃分段切周胶囊（< | >）+ 同质感圆形「⋯」按钮
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeekSegmentedGlassPill(
                        backdrop = wallpaperBackdrop,
                        onPrev = { onSwitchWeek(-1) },
                        onNext = { onSwitchWeek(1) }
                    )
                    LiquidGlassSurface(
                        backdrop = wallpaperBackdrop,
                        shape = CircleShape,
                        cornerRadius = 18.dp,
                        blurRadius = 12.dp,
                        tint = Color.White.copy(alpha = 0.36f),
                        refractionStrength = 10.dp,
                        shadowElevation = 6.dp,
                        pressable = true,
                        onClick = onOpenAdjust,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val r = 1.7.dp.toPx()
                            val cy = size.height / 2f
                            val cx = size.width / 2f
                            val gap = 5.2.dp.toPx()
                            drawCircle(ScheduleTextPrimary, radius = r, center = Offset(cx - gap, cy))
                            drawCircle(ScheduleTextPrimary, radius = r, center = Offset(cx, cy))
                            drawCircle(ScheduleTextPrimary, radius = r, center = Offset(cx + gap, cy))
                        }
                    }
                }
            }
        }

        // ===== 玻璃感主面板（外框静止 + 定向镜面高光，Pager 仅在内部滑动） =====
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = panelShape,
                    clip = false,
                    ambientColor = SchedulePanelShadow,
                    spotColor = SchedulePanelShadow
                )
                .clip(panelShape)
                .background(SchedulePanelBg)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        0f to GlassBorderTopLeft,
                        0.38f to GlassBorderMid,
                        0.62f to GlassBorderMid,
                        1f to GlassBorderBottomRight
                    ),
                    shape = panelShape
                )
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { it },
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val pageWeek = ScheduleViewUtil.pageToWeek(pageIndex, maxWeek)
                val pageCourses = remember(courses, pageWeek) { filterCoursesByWeek(courses, pageWeek) }
                val pageDateLabels = remember(termStartDate, pageWeek) {
                    ScheduleViewUtil.weekDateLabels(termStartDate, pageWeek)
                }
                val pageMonthLabel = remember(termStartDate, pageWeek) {
                    ScheduleViewUtil.monthLabel(termStartDate, pageWeek)
                }
                val isCurrentWeekPage = pageWeek == realWeek
                val pageTodayIndex = if (isCurrentWeekPage) liveTodayDayIndex else -1
                val pageHolidays = remember(termStartDate, pageWeek, holidayVersion) {
                    weekHolidayFlags(pageWeek)
                }
                val hintText = if (isCurrentWeekPage) {
                    "提示：左右滑动可切换周次；查看其他周时双击空白处回到本周"
                } else {
                    "第${pageWeek}周（非本周）· 左右滑动切周，点击「回到本周」或双击空白处返回"
                }
                CourseGridView(
                    courses = pageCourses,
                    timeSlots = timeSlots,
                    sideDateLabels = pageDateLabels,
                    monthLabel = pageMonthLabel,
                    todayIndex = pageTodayIndex,
                    restFlags = pageHolidays.restFlags,
                    workFlags = pageHolidays.workFlags,
                    lineWeightSolid = lineWeightSolid,
                    fontScaleKey = fontScaleKey,
                    cardStyle = cardStyle,
                    cardRadiusDp = cardRadiusDp,
                    rowHeightKey = rowHeightKey,
                    autoHideWeekend = autoHideWeekend,
                    hideTeacher = hideTeacher,
                    teacherOnlyMode = teacherOnlyMode,
                    nowMinutes = liveNowMinutes,
                    isCurrentWeek = isCurrentWeekPage,
                    bottomHintText = hintText,
                    bottomAvoidPadding = bottomAvoidPadding,
                    onCourseClick = onCourseClick,
                    onBlankDoubleTap = {
                        if (pageWeek != realWeek) jumpBackToRealWeek()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (courses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color(0xE6FFFFFF),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "当前暂无课程",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = ScheduleTextSecondary
                            )
                            Text(
                                text = "点击右上角「⋯」导入或手动添加课程",
                                fontSize = 11.sp,
                                color = ScheduleTextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 液态玻璃分段切周胶囊（左上一周 / 中间 1px 分割线 / 右下一周，各自带按压微弹） */
@Composable
private fun WeekSegmentedGlassPill(
    backdrop: LiquidGlassBackdrop?,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        blurRadius = 12.dp,
        tint = Color.White.copy(alpha = 0.36f),
        refractionStrength = 10.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(77.dp)
            .height(36.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .glassPressBounce(prevInteraction, pressedScale = 0.88f)
                    .clickable(
                        interactionSource = prevInteraction,
                        indication = null,
                        onClick = onPrev
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(com.yuruan.neuqassist.R.drawable.ic_week_prev),
                    contentDescription = "上一周",
                    tint = ScheduleTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(ScheduleTextPrimary.copy(alpha = 0.09f))
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .glassPressBounce(nextInteraction, pressedScale = 0.88f)
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = null,
                        onClick = onNext
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(com.yuruan.neuqassist.R.drawable.ic_week_next),
                    contentDescription = "下一周",
                    tint = ScheduleTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 课程预览半模态 —— 移植自 HarmonyOS 端 ScheduleView.ets 的 CoursePreview
 */
@Composable
fun CoursePreviewSheet(
    course: CourseItem,
    currentWeek: Int,
    slotTimeText: (Int, Int) -> String,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val place = com.yuruan.neuqassist.data.splitCoursePlace(course.position)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        CoursePalette[course.colorIndex % CoursePalette.size],
                        CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = course.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
        PreviewRow("时间", "周${dayChar(course.day)} · ${slotTimeText(course.startSection, course.endSection)}")
        PreviewRow("教师", course.teacher)
        PreviewRow(
            "地点",
            if (place.building.isNotEmpty() || place.room.isNotEmpty()) {
                "${place.building}${if (place.room.isNotEmpty()) " ${place.room}" else ""}".trim()
            } else ""
        )
        PreviewRow("周次", weeksText(course.weeks, currentWeek))
        PreviewRow("备注", course.remark)

        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(42.dp),
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(21.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("✏️ 编辑该课程", fontSize = 14.sp, color = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    if (value.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceGrey, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(label, fontSize = 12.sp, color = TextTertiary, modifier = Modifier.width(52.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun dayChar(day: Int): String =
    if (day in 1..7) listOf("一", "二", "三", "四", "五", "六", "日")[day - 1] else "?"

private fun currentClockSnapshot(): Pair<Int, Int> {
    val cal = Calendar.getInstance()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val w = cal.get(Calendar.DAY_OF_WEEK)
    val dayIdx = if (w == Calendar.SUNDAY) 6 else w - Calendar.MONDAY
    return nowMinutes to dayIdx
}

/** 生成周次文本摘要（识别全学期/单周/双周/单次/连续区间） */
fun weeksText(weeks: List<Int>, currentWeek: Int = -1): String {
    if (weeks.isEmpty()) return "未选周次"
    if (weeks.size == 20) return "全学期"
    if (weeks.size == 1) return "第${weeks[0]}周 · 单次"
    val isOdd = weeks.all { it % 2 == 1 }
    val isEven = weeks.all { it % 2 == 0 }
    val contig = weeks.indices.all { it == 0 || weeks[it] == weeks[it - 1] + 1 }
    if (isOdd) return "单周"
    if (isEven) return "双周"
    if (contig) return "第${weeks.first()}-${weeks.last()}周"
    val s = weeks.take(6).joinToString(",")
    return "第${s}${if (weeks.size > 6) "…" else ""}周"
}

/** 课程管理页（对应原端 CoursesManager） */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun CoursesManagerScreen(
    courses: List<CourseItem>,
    editingCourse: CourseItem?,
    editMode: String,
    formName: String,
    formTeacher: String,
    formPosition: String,
    formDay: Int,
    formStart: Int,
    formEnd: Int,
    formColor: Int,
    formWeeks: List<Int>,
    formSingleMode: Boolean = false,
    slotCount: Int,
    onFormName: (String) -> Unit,
    onFormTeacher: (String) -> Unit,
    onFormPosition: (String) -> Unit,
    onFormDay: (Int) -> Unit,
    onFormStart: (Int) -> Unit,
    onFormEnd: (Int) -> Unit,
    onFormColor: (Int) -> Unit,
    onToggleWeek: (Int) -> Unit,
    onApplyWeekPreset: (String) -> Unit,
    onStartAdd: () -> Unit,
    onStartEdit: (Int) -> Unit,
    onDelete: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF2F3F5))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "←",
                    fontSize = 18.sp,
                    color = TextPrimary,
                    modifier = Modifier.clickable { onBack() }.padding(4.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (editMode) {
                        "" -> "课程管理"
                        "add" -> "添加课程"
                        else -> "编辑课程"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
            }
        }

        if (editMode == "") {
            // ===== 课程列表 =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (courses.isEmpty()) {
                    Text(
                        "暂无课程，点击下方按钮添加",
                        fontSize = 13.sp,
                        color = TextTertiary,
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        textAlign = TextAlign.Center
                    )
                }
                courses.forEachIndexed { idx, c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Text(
                                    text = "${if (c.teacher.isNotEmpty()) c.teacher + " · " else ""}${if (c.position.isNotEmpty()) c.position else "未设置"}",
                                    fontSize = 11.sp,
                                    color = TextTertiary
                                )
                                Text(
                                    text = "周${dayChar(c.day)} · 第${c.startSection}-${c.endSection}节",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = weeksText(c.weeks),
                                    fontSize = 10.sp,
                                    color = if (c.weeks.size == 1) Color(0xFFB25E00) else TextTertiary
                                )
                            }
                            Text("✏️", fontSize = 16.sp, modifier = Modifier.clickable { onStartEdit(idx) }.padding(8.dp))
                            Text("🗑", fontSize = 16.sp, modifier = Modifier.clickable { onDelete(c.id) }.padding(8.dp))
                        }
                    }
                }
            }
            Surface(
                onClick = onStartAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .height(44.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("+ 添加课程", fontSize = 14.sp, color = Color.White)
                }
            }
        } else {
            // ===== 添加/编辑表单 =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FormLabel("课程名称")
                com.yuruan.neuqassist.ui.AppTextField(formName, onFormName, "如：高等数学")
                FormLabel("教师")
                com.yuruan.neuqassist.ui.AppTextField(formTeacher, onFormTeacher, "选填")
                FormLabel("上课地点")
                com.yuruan.neuqassist.ui.AppTextField(formPosition, onFormPosition, "如：科技楼S402")

                FormLabel("星期")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { d, ch ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (formDay == d + 1) MaterialTheme.colorScheme.primary else SurfaceLight,
                                    CircleShape
                                )
                                .clickable { onFormDay(d + 1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                ch,
                                fontSize = 13.sp,
                                color = if (formDay == d + 1) Color.White else TextPrimary
                            )
                        }
                    }
                }

                FormLabel("节次：第 $formStart - $formEnd 节")
                val baseMax = if (slotCount > 0) slotCount else 12
                val startUpper = maxOf(baseMax, formStart, 1)
                val endUpper = maxOf(baseMax, formEnd, formStart)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        "开始",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (s in 1..startUpper) {
                            SectionChip("$s", formStart == s) { onFormStart(s) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        "结束",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (e in formStart..endUpper) {
                            SectionChip("$e", formEnd == e) { onFormEnd(e) }
                        }
                    }
                }

                FormLabel("周次")
                val presetKey = weekPresetKey(formWeeks, formSingleMode)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "全学期", "odd" to "单周", "even" to "双周",
                        "first" to "前半", "last" to "后半", "single" to "单次"
                    ).forEach { (k, label) ->
                        SectionChip(label, presetKey == k) { onApplyWeekPreset(k) }
                    }
                }
                // 周次数字（FlowRow）
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (w in 1..20) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    if (w in formWeeks) MaterialTheme.colorScheme.primary else SurfaceLight,
                                    CircleShape
                                )
                                .clickable { onToggleWeek(w) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$w",
                                fontSize = 11.sp,
                                color = if (w in formWeeks) Color.White else TextPrimary
                            )
                        }
                    }
                }
                if (presetKey == "single") {
                    Text(
                        "单次课仅在该周显示，可用于考试、补课、活动提醒",
                        fontSize = 10.sp,
                        color = Color(0xFFB25E00)
                    )
                }
                Text("已选：${weeksText(formWeeks)}", fontSize = 11.sp, color = TextSecondary)

                FormLabel("颜色")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoursePalette.forEachIndexed { ci, c ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(c, CircleShape)
                                .then(
                                    if (formColor == ci) {
                                        Modifier.border(2.dp, TextPrimary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { onFormColor(ci) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Surface(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .height(44.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("保存", fontSize = 15.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, fontSize = 12.sp, color = TextTertiary, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun SectionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primary else SurfaceLight,
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (selected) Color.White else TextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/** 当前表单命中的预设键 */
fun weekPresetKey(formWeeks: List<Int>, singleMode: Boolean = false): String = when {
    formWeeks == ScheduleViewUtil.allWeeks() -> "all"
    formWeeks == ScheduleViewUtil.oddWeeks() -> "odd"
    formWeeks == ScheduleViewUtil.evenWeeks() -> "even"
    formWeeks == ScheduleViewUtil.firstHalfWeeks() -> "first"
    formWeeks == ScheduleViewUtil.lastHalfWeeks() -> "last"
    singleMode -> "single"
    else -> "custom"
}
