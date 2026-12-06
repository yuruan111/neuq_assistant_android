package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.Personalize
import com.yuruan.neuqassist.data.ScheduleViewUtil
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.data.WeekHolidayFlags
import com.yuruan.neuqassist.data.filterCoursesByWeek
import com.yuruan.neuqassist.ui.AppTextField
import com.yuruan.neuqassist.ui.Chip
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.LiquidGlassSurface
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.AppSheetScaffold
import com.yuruan.neuqassist.ui.components.EmptyState
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SheetKvPanel
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.AppTracking
import com.yuruan.neuqassist.ui.theme.CoursePalette
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.LocalWallpaperActive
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
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val primary = MaterialTheme.colorScheme.primary
    val headerParts = remember(headDateText) { headDateText.split(" ", limit = 2) }
    val panelShape = RoundedCornerShape(topStart = AppRadius.Lg, topEnd = AppRadius.Lg)
    val displayCourses = remember(courses, displayWeek) { filterCoursesByWeek(courses, displayWeek) }
    val displaySummary = remember(
        displayWeek,
        realWeek,
        displayCourses,
        timeSlots,
        liveTodayDayIndex,
        liveNowMinutes
    ) {
        if (displayWeek != realWeek) {
            "非本周 · 左右切换"
        } else {
            val todayCourses = displayCourses.filter { it.day - 1 == liveTodayDayIndex }
            if (todayCourses.isEmpty()) {
                "今日无课"
            } else {
                val states = resolveCourseStates(
                    courses = todayCourses,
                    timeSlots = timeSlots,
                    todayDayIndex = liveTodayDayIndex,
                    nowMinutes = liveNowMinutes,
                    isCurrentWeek = true,
                    isPastWeek = false
                )
                val hasOngoing = states.values.any { it.state == CourseTimeState.ONGOING }
                if (hasOngoing) "今日 ${todayCourses.size} 节课 · 正在上课" else "今日 ${todayCourses.size} 节课"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // ===== 课表顶栏：第 1 行大日期+周几 & 切周/调整玻璃钮；第 2 行周次胶囊+回到本周 & 今日课数摘要 =====
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AppSpace.Space4, end = AppSpace.Space4, top = AppSpace.Space1, bottom = AppSpace.Space2)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = AppFontSize.Display,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = AppTracking.Display,
                                fontFeatureSettings = AppTracking.TABULAR_NUMS,
                                color = colors.textPrimary
                            )
                        ) {
                            append(headerParts.getOrElse(0) { headDateText })
                        }
                        val weekdayPart = headerParts.getOrNull(1)
                        if (!weekdayPart.isNullOrEmpty()) {
                            append("  ")
                            withStyle(
                                SpanStyle(
                                    fontSize = AppFontSize.Headline,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (wpActive) colors.wpChromeTextSecondary else colors.textSecondary
                                )
                            ) {
                                append(weekdayPart)
                            }
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // 右侧：液态玻璃分段切周胶囊（< | >）+ 同质感圆形「⋯」按钮
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        blurRadius = 16.dp,
                        tint = colors.glassButtonTint,
                        refractionStrength = 10.dp,
                        shadowElevation = 6.dp,
                        pressable = true,
                        onClick = onOpenAdjust,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val r = 1.65.dp.toPx()
                            val cy = size.height / 2f
                            val cx = size.width / 2f
                            val gap = 5.2.dp.toPx()
                            drawCircle(colors.textPrimary, radius = r, center = Offset(cx - gap, cy))
                            drawCircle(colors.textPrimary, radius = r, center = Offset(cx, cy))
                            drawCircle(colors.textPrimary, radius = r, center = Offset(cx + gap, cy))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 第 X 周胶囊（壁纸沉浸态转为磨砂白胶囊以维持背景上可读性）
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .then(
                                if (wpActive) {
                                    Modifier.shadow(
                                        elevation = 2.dp,
                                        shape = RoundedCornerShape(AppRadius.Full),
                                        clip = false,
                                        ambientColor = colors.shadowPanel,
                                        spotColor = colors.shadowPanel
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clip(RoundedCornerShape(AppRadius.Full))
                            .background(
                                if (wpActive) colors.wpWeekBadgeBg
                                else primary.copy(alpha = if (colors.isDark) 0.22f else 0.10f)
                            )
                            .then(
                                if (wpActive) {
                                    Modifier.border(1.dp, colors.wpWeekBadgeBorder, RoundedCornerShape(AppRadius.Full))
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "第 $displayWeek 周",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                            color = primary,
                            maxLines = 1
                        )
                    }

                    // 非本周时显示纯白发丝描边「回到本周」胶囊
                    if (displayWeek != realWeek) {
                        val backInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .glassPressBounce(backInteraction)
                                .clip(RoundedCornerShape(AppRadius.Full))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.hairline, RoundedCornerShape(AppRadius.Full))
                                .clickable(
                                    interactionSource = backInteraction,
                                    indication = null,
                                    onClick = jumpBackToRealWeek
                                )
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "回到本周",
                                fontSize = AppFontSize.Caption,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    // 隐藏教师姓名时保留「看教师 / 看课程」快捷切换胶囊
                    if (hideTeacher) {
                        val activeInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .glassPressBounce(activeInteraction)
                                .clip(RoundedCornerShape(AppRadius.Full))
                                .background(if (teacherOnlyMode) primary else colors.surfaceCard)
                                .then(
                                    if (!teacherOnlyMode) {
                                        Modifier.border(1.dp, colors.hairline, RoundedCornerShape(AppRadius.Full))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = activeInteraction,
                                    indication = null
                                ) { teacherOnlyMode = !teacherOnlyMode }
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (teacherOnlyMode) "看课程" else "看教师",
                                fontSize = AppFontSize.Caption,
                                fontWeight = FontWeight.SemiBold,
                                color = if (teacherOnlyMode) colors.textOnAccent else primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = displaySummary,
                    fontSize = AppFontSize.Caption,
                    fontWeight = if (wpActive) FontWeight.SemiBold else FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                    color = if (wpActive) colors.wpChromeTextLabel else colors.textTertiary,
                    maxLines = 1
                )
            }
        }

        // ===== 统一课表面板（柔和态纯白，壁纸沉浸态自动切换为 66% 轻玻璃 + 顶部高光镜面边，Pager 仅在内部滑动） =====
        val schedTopHighlight = colors.wpPanelTopHighlight
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .shadow(
                    elevation = if (colors.isDark) 4.dp else 10.dp,
                    shape = panelShape,
                    clip = false,
                    ambientColor = colors.shadowPanel,
                    spotColor = colors.shadowPanel
                )
                .clip(panelShape)
                .background(if (wpActive) colors.wpSchedPanelBg else colors.surfaceCard)
                .then(
                    when {
                        wpActive -> Modifier
                            .border(1.dp, colors.wpPanelBorder, panelShape)
                            .drawWithContent {
                                drawContent()
                                val stroke = 1.dp.toPx()
                                drawLine(
                                    color = schedTopHighlight,
                                    start = Offset(0f, stroke / 2f),
                                    end = Offset(size.width, stroke / 2f),
                                    strokeWidth = stroke
                                )
                            }
                        colors.isDark -> Modifier.border(0.5.dp, colors.hairline, panelShape)
                        else -> Modifier
                    }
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
                val isPastWeekPage = pageWeek < realWeek
                val pageTodayIndex = if (isCurrentWeekPage) liveTodayDayIndex else -1
                val pageHolidays = remember(termStartDate, pageWeek, holidayVersion) {
                    weekHolidayFlags(pageWeek)
                }
                val hintText = "左右切周 · 点击课程查看详情与编辑"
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
                    isPastWeek = isPastWeekPage,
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
                        .padding(AppSpace.Space6),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = colors.surfaceCard,
                        shape = RoundedCornerShape(AppRadius.Md),
                        border = BorderStroke(1.dp, colors.borderGlass)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = AppSpace.Space3),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                        ) {
                            Text(
                                text = "当前暂无课程",
                                fontSize = AppFontSize.Body,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "点击右上角「⋯」导入或手动添加课程",
                                fontSize = AppFontSize.Micro,
                                color = colors.textTertiary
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
    val colors = LocalAppColors.current
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(AppRadius.Full),
        cornerRadius = 18.dp,
        blurRadius = 12.dp,
        tint = colors.glassButtonTint,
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
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(colors.lineSubtle)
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
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 课程预览半模态 —— 统一 .sheet-panel 键值卡风格（色点+粗体课名 + 发丝线键值面板）
 */
@Composable
fun CoursePreviewSheet(
    course: CourseItem,
    currentWeek: Int,
    slotTimeText: (Int, Int) -> String,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val place = com.yuruan.neuqassist.data.splitCoursePlace(course.position)
    val safeColorIdx = ((course.colorIndex % CoursePalette.size) + CoursePalette.size) % CoursePalette.size
    val placeText = if (place.building.isNotEmpty() || place.room.isNotEmpty()) {
        "${place.building}${if (place.room.isNotEmpty()) " ${place.room}" else ""}".trim()
    } else ""

    AppSheetScaffold(
        title = "课程详情",
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(text = "编辑该课程", onClick = onEdit)
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .background(CoursePalette[safeColorIdx], CircleShape)
            )
            Text(
                text = course.name,
                fontSize = AppFontSize.Title,
                fontWeight = FontWeight.Bold,
                letterSpacing = AppTracking.Title,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        SheetKvPanel(
            rows = listOf(
                "时间" to "周${dayChar(course.day)} · ${slotTimeText(course.startSection, course.endSection)}",
                "教师" to course.teacher,
                "地点" to placeText,
                "周次" to weeksText(course.weeks, currentWeek),
                "备注" to course.remark
            ),
            maxValueLines = mapOf("备注" to 12)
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
@OptIn(ExperimentalLayoutApi::class)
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
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageFallback)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.sheetBg)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        ) {
            PageHeader(
                title = when (editMode) {
                    "" -> "课程管理"
                    "add" -> "添加课程"
                    else -> "编辑课程"
                },
                style = PageHeaderStyle.Compact,
                onBack = onBack
            )
        }

        if (editMode == "") {
            // ===== 课程列表 =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(AppSpace.Space3),
                verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                if (courses.isEmpty()) {
                    AppGlassCard {
                        EmptyState(
                            title = "暂无课程",
                            subtitle = "点击下方按钮手动添加课程"
                        )
                    }
                }
                courses.forEachIndexed { idx, c ->
                    AppGlassCard(
                        cornerRadius = AppRadius.Sm,
                        padding = PaddingValues(horizontal = AppSpace.Space3, vertical = AppSpace.Space2)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotIdx = ((c.colorIndex % CoursePalette.size) + CoursePalette.size) % CoursePalette.size
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(CoursePalette[dotIdx], CircleShape)
                            )
                            Spacer(modifier = Modifier.width(AppSpace.Space2))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = c.name,
                                    fontSize = AppFontSize.Body,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (c.teacher.isNotEmpty()) c.teacher + " · " else ""}${if (c.position.isNotEmpty()) c.position else "未设置"}",
                                    fontSize = AppFontSize.Micro,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "周${dayChar(c.day)} · 第${c.startSection}-${c.endSection}节 · ${weeksText(c.weeks)}",
                                    fontSize = AppFontSize.Micro,
                                    color = if (c.weeks.size == 1) colors.warning else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onStartEdit(idx) }) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "编辑",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(c.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "删除",
                                    tint = colors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            PrimaryButton(
                text = "+ 添加课程",
                onClick = onStartAdd,
                modifier = Modifier.padding(AppSpace.Space3)
            )
        } else {
            // ===== 添加/编辑表单 =====
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpace.Space4, vertical = AppSpace.Space3),
                verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
            ) {
                FormLabel("课程名称")
                AppTextField(formName, onFormName, "如：高等数学")
                FormLabel("教师")
                AppTextField(formTeacher, onFormTeacher, "选填")
                FormLabel("上课地点")
                AppTextField(formPosition, onFormPosition, "如：科技楼S402")

                FormLabel("星期")
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { d, ch ->
                        val selected = formDay == d + 1
                        val interactionSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                                .clip(CircleShape)
                                .background(
                                    if (selected) primary.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
                                    else colors.surfaceSubtle
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) primary else colors.lineSubtle,
                                    shape = CircleShape
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onFormDay(d + 1) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch,
                                fontSize = AppFontSize.Caption,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) primary else colors.textPrimary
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
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "开始",
                        fontSize = AppFontSize.Caption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = AppSpace.Space1)
                    )
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1),
                        verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                    ) {
                        for (s in 1..startUpper) {
                            SectionChip("$s", formStart == s) { onFormStart(s) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "结束",
                        fontSize = AppFontSize.Caption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = AppSpace.Space1)
                    )
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1),
                        verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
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
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                ) {
                    listOf(
                        "all" to "全学期", "odd" to "单周", "even" to "双周",
                        "first" to "前半", "last" to "后半", "single" to "单次"
                    ).forEach { (k, label) ->
                        SectionChip(label, presetKey == k) { onApplyWeekPreset(k) }
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                ) {
                    for (w in 1..20) {
                        val selected = w in formWeeks
                        val interactionSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                                .clip(CircleShape)
                                .background(
                                    if (selected) primary.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
                                    else colors.surfaceSubtle
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) primary else colors.lineSubtle,
                                    shape = CircleShape
                                )
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onToggleWeek(w) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$w",
                                fontSize = AppFontSize.Micro,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) primary else colors.textPrimary
                            )
                        }
                    }
                }
                if (presetKey == "single") {
                    Text(
                        text = "单次课仅在该周显示，可用于考试、补课、活动提醒",
                        fontSize = AppFontSize.Micro,
                        color = colors.warning
                    )
                }
                Text(
                    text = "已选：${weeksText(formWeeks)}",
                    fontSize = AppFontSize.Caption,
                    color = colors.textSecondary
                )

                FormLabel("颜色")
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                    CoursePalette.forEachIndexed { ci, c ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c, CircleShape)
                                .then(
                                    if (formColor == ci) {
                                        Modifier.border(2.dp, colors.textPrimary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { onFormColor(ci) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(AppSpace.Space2))
            }
            PrimaryButton(
                text = "保存",
                onClick = onSave,
                modifier = Modifier.padding(AppSpace.Space3)
            )
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        fontSize = AppFontSize.Caption,
        fontWeight = FontWeight.Medium,
        color = colors.textSecondary,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SectionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Chip(
        item = text,
        selected = selected,
        onClick = onClick,
        variant = ChipVariant.Soft
    )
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
