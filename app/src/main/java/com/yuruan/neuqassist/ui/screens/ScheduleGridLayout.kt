package com.yuruan.neuqassist.ui.screens

import com.yuruan.neuqassist.data.CourseBlockLayout
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.ScheduleViewUtil
import com.yuruan.neuqassist.data.TimeSlot

/** 课间长间隔分隔信息（如午休、晚饭） */
internal data class BreakGap(
    val afterSlotIndex: Int,
    val label: String,
    val topDp: Float,
    val heightDp: Float
)

/** 课表纵向空间度量模型（统一驱动节次栏、分隔行、晚课折叠条、课程块与双击空白判定） */
internal data class GridRowMetrics(
    val visibleSlotCount: Int,
    val canFoldEvening: Boolean,
    val eveningFolded: Boolean,
    val eveningFoldStartSection: Int,
    val eveningFoldEndSection: Int,
    val breakGaps: List<BreakGap>,
    val slotTopDp: List<Float>,
    val slotHeightDp: Float,
    val foldRowTopDp: Float?,
    val foldRowHeightDp: Float,
    val totalHeightDp: Float
)

/** 课程时间状态枚举 */
internal enum class CourseTimeState {
    PAST,
    ONGOING,
    NEXT,
    UPCOMING
}

/** 课程状态计算结果（progress 仅在 ONGOING 时取 0f..1f） */
internal data class CourseStateInfo(
    val state: CourseTimeState,
    val progress: Float = 0f
)

/** 当前时间指示线纵坐标与节次高亮状态 */
internal data class TimelinePosition(
    val yDp: Float,
    val activeSlotIndex: Int,
    val timeText: String
)

/**
 * 构建课表纵向坐标度量：
 * - 当总节次 > 8 且本周无 9 节及以后课程时支持折叠晚课；
 * - 对相邻两节间隔 ≥ 40 分钟的位置自动插入「午休 / 晚饭 / 课间」分隔行；
 * - 所有坐标均以 dp 累计输出，保证课程块定位与双击空白命中完全同步。
 */
internal fun buildGridRowMetrics(
    timeSlots: List<TimeSlot>,
    weekCourses: List<CourseItem>,
    eveningExpanded: Boolean,
    slotHeightDp: Float,
    gapHeightDp: Float = 20f,
    foldRowHeightDp: Float = 42f
): GridRowMetrics {
    val totalSlots = if (timeSlots.isEmpty()) 12 else timeSlots.size
    val safeSlotH = slotHeightDp.coerceAtLeast(1f)
    val safeGapH = gapHeightDp.coerceAtLeast(0f)
    val safeFoldH = foldRowHeightDp.coerceAtLeast(0f)

    val canFoldEvening = totalSlots > 8 && weekCourses.none { it.endSection >= 9 }
    val eveningFolded = canFoldEvening && !eveningExpanded
    val visibleSlotCount = if (eveningFolded) 8 else totalSlots

    val slotTopDp = ArrayList<Float>(visibleSlotCount)
    val breakGaps = mutableListOf<BreakGap>()
    var y = 0f

    for (i in 0 until visibleSlotCount) {
        slotTopDp.add(y)
        y += safeSlotH
        if (i < visibleSlotCount - 1 && i + 1 < timeSlots.size) {
            val endMin = ScheduleViewUtil.toMinutes(timeSlots[i].endTime)
            val nextStartMin = ScheduleViewUtil.toMinutes(timeSlots[i + 1].startTime)
            if (endMin >= 0 && nextStartMin >= 0 && nextStartMin - endMin >= 40) {
                val label = when {
                    endMin < 14 * 60 -> "午休"
                    endMin < 20 * 60 -> "晚饭"
                    else -> "课间"
                }
                breakGaps.add(
                    BreakGap(
                        afterSlotIndex = i,
                        label = label,
                        topDp = y,
                        heightDp = safeGapH
                    )
                )
                y += safeGapH
            }
        }
    }

    val foldRowTopDp = if (eveningFolded) y else null
    if (eveningFolded) {
        y += safeFoldH
    }

    return GridRowMetrics(
        visibleSlotCount = visibleSlotCount,
        canFoldEvening = canFoldEvening,
        eveningFolded = eveningFolded,
        eveningFoldStartSection = 9,
        eveningFoldEndSection = totalSlots,
        breakGaps = breakGaps,
        slotTopDp = slotTopDp,
        slotHeightDp = safeSlotH,
        foldRowTopDp = foldRowTopDp,
        foldRowHeightDp = safeFoldH,
        totalHeightDp = y
    )
}

/** 计算课程块在自适应网格中的纵向起止位置 (topDp, heightDp) */
internal fun resolveCourseVerticalBoundsDp(
    startSection: Int,
    endSection: Int,
    metrics: GridRowMetrics
): Pair<Float, Float> {
    if (metrics.visibleSlotCount <= 0 || metrics.slotTopDp.isEmpty()) return 0f to 0f
    val s = (startSection - 1).coerceIn(0, metrics.visibleSlotCount - 1)
    val e = (endSection - 1).coerceIn(s, metrics.visibleSlotCount - 1)
    val topDp = metrics.slotTopDp[s]
    val bottomDp = metrics.slotTopDp[e] + metrics.slotHeightDp
    return topDp to (bottomDp - topDp).coerceAtLeast(metrics.slotHeightDp)
}

/** 判断双击坐标是否落在天列空白区域（未命中任何可见课程块） */
internal fun isBlankDoubleTapPoint(
    xPx: Float,
    yPx: Float,
    colWidthPx: Float,
    dayLayouts: List<CourseBlockLayout>,
    metrics: GridRowMetrics,
    density: Float,
    slopPx: Float = 4f
): Boolean {
    if (colWidthPx <= 0f || density <= 0f) return true
    for (layout in dayLayouts) {
        if (metrics.eveningFolded && layout.course.startSection > metrics.visibleSlotCount) {
            continue
        }
        val left = colWidthPx * (layout.subColumnIndex.toFloat() / layout.subColumnCount)
        val right = left + colWidthPx / layout.subColumnCount
        val (topDp, heightDp) = resolveCourseVerticalBoundsDp(
            startSection = layout.course.startSection,
            endSection = layout.course.endSection,
            metrics = metrics
        )
        val top = topDp * density
        val bottom = (topDp + heightDp) * density
        if (xPx in (left - slopPx)..(right + slopPx) &&
            yPx in (top - slopPx)..(bottom + slopPx)
        ) {
            return false
        }
    }
    return true
}

/**
 * 判定课表课程时间状态：
 * - 先前周（isPastWeek == true）：全部 PAST；
 * - 未来周（!isCurrentWeek）：全部 UPCOMING；
 * - 本周：已结束 → PAST；正在上 → ONGOING + 进度；剩余最早开课（含同时开始的并排课）→ NEXT。
 */
internal fun resolveCourseStates(
    courses: List<CourseItem>,
    timeSlots: List<TimeSlot>,
    todayDayIndex: Int,
    nowMinutes: Int,
    isCurrentWeek: Boolean,
    isPastWeek: Boolean = false
): Map<String, CourseStateInfo> {
    if (courses.isEmpty()) return emptyMap()
    val result = HashMap<String, CourseStateInfo>(courses.size)
    if (isPastWeek) {
        for (c in courses) {
            result[c.id] = CourseStateInfo(CourseTimeState.PAST)
        }
        return result
    }
    if (!isCurrentWeek || todayDayIndex !in 0..6 || nowMinutes < 0 || timeSlots.isEmpty()) {
        for (c in courses) {
            result[c.id] = CourseStateInfo(CourseTimeState.UPCOMING)
        }
        return result
    }

    data class FutureCandidate(
        val course: CourseItem,
        val dayIdx: Int,
        val startMin: Int
    )

    val future = mutableListOf<FutureCandidate>()
    for (c in courses) {
        val dayIdx = c.day - 1
        val startIdx = (c.startSection - 1).coerceIn(0, timeSlots.lastIndex)
        val endIdx = (c.endSection - 1).coerceIn(startIdx, timeSlots.lastIndex)
        val startMin = ScheduleViewUtil.toMinutes(timeSlots[startIdx].startTime)
        val endMin = ScheduleViewUtil.toMinutes(timeSlots[endIdx].endTime)

        if (dayIdx < todayDayIndex) {
            result[c.id] = CourseStateInfo(CourseTimeState.PAST)
            continue
        }
        if (startMin < 0 || endMin <= startMin) {
            result[c.id] = CourseStateInfo(CourseTimeState.UPCOMING)
            continue
        }
        if (dayIdx == todayDayIndex) {
            when {
                nowMinutes >= endMin -> result[c.id] = CourseStateInfo(CourseTimeState.PAST)
                nowMinutes in startMin until endMin -> {
                    val progress = ((nowMinutes - startMin).toFloat() / (endMin - startMin))
                        .coerceIn(0f, 1f)
                    result[c.id] = CourseStateInfo(CourseTimeState.ONGOING, progress)
                }
                else -> future.add(FutureCandidate(c, dayIdx, startMin))
            }
        } else {
            future.add(FutureCandidate(c, dayIdx, startMin))
        }
    }

    if (future.isNotEmpty()) {
        val earliest = future.minWithOrNull(
            compareBy<FutureCandidate> { it.dayIdx }
                .thenBy { it.startMin }
                .thenBy { it.course.startSection }
        )
        for (item in future) {
            val isNext = earliest != null &&
                item.dayIdx == earliest.dayIdx &&
                item.startMin == earliest.startMin
            result[item.course.id] = CourseStateInfo(
                if (isNext) CourseTimeState.NEXT else CourseTimeState.UPCOMING
            )
        }
    }
    return result
}

/**
 * 按当前分钟数计算时间线纵坐标：
 * - 落在节次内：按起止时间线性插值，并高亮该节次号；
 * - 落在课间长分隔（如午休/晚饭）：在分隔行内部插值；
 * - 落在普通短课间：贴靠下一节上沿边界；
 * - 早于首节或已过当前可见末节结束时间：返回 null。
 */
internal fun resolveTimelinePosition(
    timeSlots: List<TimeSlot>,
    nowMinutes: Int,
    metrics: GridRowMetrics
): TimelinePosition? {
    if (nowMinutes < 0 || metrics.visibleSlotCount <= 0 || timeSlots.isEmpty()) return null
    val count = minOf(metrics.visibleSlotCount, timeSlots.size, metrics.slotTopDp.size)
    if (count <= 0) return null

    val intervals = ArrayList<Pair<Int, Int>>(count)
    for (i in 0 until count) {
        val s = ScheduleViewUtil.toMinutes(timeSlots[i].startTime)
        val e = ScheduleViewUtil.toMinutes(timeSlots[i].endTime)
        if (s < 0 || e <= s) return null
        intervals.add(s to e)
    }

    val firstStart = intervals.first().first
    val lastEnd = intervals.last().second
    if (nowMinutes < firstStart || nowMinutes > lastEnd) return null

    val label = ScheduleViewUtil.fromMinutes(nowMinutes)
    for (i in 0 until count) {
        val (s, e) = intervals[i]
        if (nowMinutes in s until e) {
            val ratio = ((nowMinutes - s).toFloat() / (e - s).coerceAtLeast(1)).coerceIn(0f, 1f)
            val yDp = metrics.slotTopDp[i] + metrics.slotHeightDp * ratio
            return TimelinePosition(yDp = yDp, activeSlotIndex = i, timeText = label)
        }
        if (i + 1 < count) {
            val nextStart = intervals[i + 1].first
            if (nowMinutes in e until nextStart) {
                val gap = metrics.breakGaps.firstOrNull { it.afterSlotIndex == i }
                val yDp = if (gap != null && nextStart > e) {
                    val ratio = ((nowMinutes - e).toFloat() / (nextStart - e)).coerceIn(0f, 1f)
                    gap.topDp + gap.heightDp * ratio
                } else {
                    metrics.slotTopDp[i + 1]
                }
                return TimelinePosition(yDp = yDp, activeSlotIndex = -1, timeText = label)
            }
        }
    }
    if (nowMinutes == lastEnd) {
        val lastBottom = metrics.slotTopDp[count - 1] + metrics.slotHeightDp
        return TimelinePosition(yDp = lastBottom, activeSlotIndex = -1, timeText = label)
    }
    return null
}
