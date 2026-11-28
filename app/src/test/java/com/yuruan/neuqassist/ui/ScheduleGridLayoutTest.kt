package com.yuruan.neuqassist.ui

import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.NEUQ_TIME_SLOTS
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.data.layoutCourseBlocks
import com.yuruan.neuqassist.ui.screens.CourseTimeState
import com.yuruan.neuqassist.ui.screens.buildGridRowMetrics
import com.yuruan.neuqassist.ui.screens.isBlankDoubleTapPoint
import com.yuruan.neuqassist.ui.screens.resolveCourseStates
import com.yuruan.neuqassist.ui.screens.resolveCourseVerticalBoundsDp
import com.yuruan.neuqassist.ui.screens.resolveTimelinePosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleGridLayoutTest {

    private fun course(
        id: String,
        day: Int,
        start: Int,
        end: Int
    ) = CourseItem(
        id = id,
        name = "课程$id",
        teacher = "教师",
        position = "工学馆 302",
        day = day,
        startSection = start,
        endSection = end,
        colorIndex = 0,
        weeks = listOf(1)
    )

    @Test
    fun buildsMetricsWithBreakGapsAndEveningFolding() {
        val dayCourses = listOf(course("m1", 1, 1, 2), course("a1", 1, 5, 6))
        val folded = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = dayCourses,
            eveningExpanded = false,
            slotHeightDp = 60f,
            gapHeightDp = 20f,
            foldRowHeightDp = 42f
        )
        assertTrue(folded.canFoldEvening)
        assertTrue(folded.eveningFolded)
        assertEquals(8, folded.visibleSlotCount)
        // 第 4 节(11:40) 到 第 5 节(14:00) 间隔 140 分钟 → 午休；折叠后不渲染晚饭分隔
        assertEquals(1, folded.breakGaps.size)
        assertEquals("午休", folded.breakGaps[0].label)
        assertEquals(3, folded.breakGaps[0].afterSlotIndex)
        assertEquals(240f, folded.breakGaps[0].topDp, 0.01f)
        assertEquals(260f, folded.slotTopDp[4], 0.01f)
        assertEquals(500f, folded.foldRowTopDp ?: -1f, 0.01f)
        assertEquals(542f, folded.totalHeightDp, 0.01f)

        // 展开或存在晚课时保留 12 节且包含午休与晚饭两个分隔
        val expanded = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = dayCourses,
            eveningExpanded = true,
            slotHeightDp = 60f,
            gapHeightDp = 20f,
            foldRowHeightDp = 42f
        )
        assertTrue(expanded.canFoldEvening)
        assertFalse(expanded.eveningFolded)
        assertEquals(12, expanded.visibleSlotCount)
        assertEquals(listOf("午休", "晚饭"), expanded.breakGaps.map { it.label })
        assertNull(expanded.foldRowTopDp)
        assertEquals(12 * 60f + 40f, expanded.totalHeightDp, 0.01f)

        val withEveningCourse = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = dayCourses + course("e1", 3, 9, 10),
            eveningExpanded = false,
            slotHeightDp = 60f
        )
        assertFalse(withEveningCourse.canFoldEvening)
        assertFalse(withEveningCourse.eveningFolded)
        assertEquals(12, withEveningCourse.visibleSlotCount)

        // 自定义少于 9 节且无长间隔时不折叠不插分隔
        val shortSlots = List(6) { idx ->
            TimeSlot("0${8 + idx}:00", "0${8 + idx}:45")
        }
        val shortMetrics = buildGridRowMetrics(shortSlots, dayCourses, eveningExpanded = false, slotHeightDp = 50f)
        assertFalse(shortMetrics.canFoldEvening)
        assertTrue(shortMetrics.breakGaps.isEmpty())
        assertEquals(300f, shortMetrics.totalHeightDp, 0.01f)
    }

    @Test
    fun syncsCourseBoundsAndBlankDoubleTapAroundLunchGap() {
        val courses = listOf(
            course("c1", 1, 3, 4),
            course("c2", 1, 5, 6)
        )
        val layouts = layoutCourseBlocks(courses).filter { it.columnIndex == 0 }
        val metrics = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = courses,
            eveningExpanded = false,
            slotHeightDp = 60f,
            gapHeightDp = 20f
        )
        val (c1Top, c1H) = resolveCourseVerticalBoundsDp(3, 4, metrics)
        assertEquals(120f, c1Top, 0.01f)
        assertEquals(120f, c1H, 0.01f)

        val (c2Top, c2H) = resolveCourseVerticalBoundsDp(5, 6, metrics)
        assertEquals(260f, c2Top, 0.01f)
        assertEquals(120f, c2H, 0.01f)

        val density = 2f
        val colWidthPx = 100f
        // 落在午休分隔带 (yDp = 250 -> yPx = 500) 应判为空白
        assertTrue(isBlankDoubleTapPoint(50f, 500f, colWidthPx, layouts, metrics, density))
        // 落在 c2 内部 (yDp = 300 -> yPx = 600) 应判为命中课程
        assertFalse(isBlankDoubleTapPoint(50f, 600f, colWidthPx, layouts, metrics, density))
        // 落在折叠行上方已过第 8 节后 (yDp = 515 -> yPx = 1030) 应判为空白
        assertTrue(isBlankDoubleTapPoint(50f, 1030f, colWidthPx, layouts, metrics, density))
    }

    @Test
    fun resolvesCourseStatesAcrossAllTimeBoundaries() {
        val list = listOf(
            course("mon", 1, 1, 2),          // 周一 08:00-09:35
            course("tue_am", 2, 1, 2),       // 周二 08:00-09:35
            course("tue_pm_a", 2, 5, 6),     // 周二 14:00-15:35（冲突副列 A）
            course("tue_pm_b", 2, 5, 6),     // 周二 14:00-15:35（冲突副列 B）
            course("tue_late", 2, 7, 8),     // 周二 16:05-17:40
            course("thu", 4, 1, 2)           // 周四 08:00-09:35
        )

        // 非本周（未来周）：全部 UPCOMING
        val nonCurrent = resolveCourseStates(list, NEUQ_TIME_SLOTS, todayDayIndex = 1, nowMinutes = 14 * 60 + 20, isCurrentWeek = false)
        assertTrue(nonCurrent.values.all { it.state == CourseTimeState.UPCOMING })

        // 先前周（isPastWeek = true）：全部 PAST
        val priorWeek = resolveCourseStates(
            list,
            NEUQ_TIME_SLOTS,
            todayDayIndex = -1,
            nowMinutes = 14 * 60 + 20,
            isCurrentWeek = false,
            isPastWeek = true
        )
        assertTrue(priorWeek.values.all { it.state == CourseTimeState.PAST })

        // 周二 07:59（课前 1 分钟）：mon 已上完，tue_am 为 NEXT
        val beforeFirst = resolveCourseStates(list, NEUQ_TIME_SLOTS, todayDayIndex = 1, nowMinutes = 7 * 60 + 59, isCurrentWeek = true)
        assertEquals(CourseTimeState.PAST, beforeFirst["mon"]?.state)
        assertEquals(CourseTimeState.NEXT, beforeFirst["tue_am"]?.state)
        assertEquals(CourseTimeState.UPCOMING, beforeFirst["tue_pm_a"]?.state)

        // 周二 08:00（正好开始）：tue_am ONGOING 进度 0，tue_pm_a/b 同为 NEXT
        val exactStart = resolveCourseStates(list, NEUQ_TIME_SLOTS, todayDayIndex = 1, nowMinutes = 8 * 60, isCurrentWeek = true)
        assertEquals(CourseTimeState.ONGOING, exactStart["tue_am"]?.state)
        assertEquals(0f, exactStart["tue_am"]?.progress ?: -1f, 0.001f)
        assertEquals(CourseTimeState.NEXT, exactStart["tue_pm_a"]?.state)
        assertEquals(CourseTimeState.NEXT, exactStart["tue_pm_b"]?.state)
        assertEquals(CourseTimeState.UPCOMING, exactStart["tue_late"]?.state)

        // 周二 14:20（第 5-6 节 14:00-15:35 = 95 分钟内第 20 分钟）：ONGOING 进度 20/95
        val duringPm = resolveCourseStates(list, NEUQ_TIME_SLOTS, todayDayIndex = 1, nowMinutes = 14 * 60 + 20, isCurrentWeek = true)
        assertEquals(CourseTimeState.PAST, duringPm["tue_am"]?.state)
        assertEquals(CourseTimeState.ONGOING, duringPm["tue_pm_a"]?.state)
        assertEquals(20f / 95f, duringPm["tue_pm_a"]?.progress ?: -1f, 0.005f)
        assertEquals(CourseTimeState.NEXT, duringPm["tue_late"]?.state)

        // 周二 17:40（正好结束第 8 节）：tue_late PAST，周四 thu 接棒成为 NEXT
        val exactEnd = resolveCourseStates(list, NEUQ_TIME_SLOTS, todayDayIndex = 1, nowMinutes = 17 * 60 + 40, isCurrentWeek = true)
        assertEquals(CourseTimeState.PAST, exactEnd["tue_late"]?.state)
        assertEquals(CourseTimeState.NEXT, exactEnd["thu"]?.state)
    }

    @Test
    fun interpolatesTimelinePositionWithinSlotsAndBreaks() {
        val metricsFolded = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = listOf(course("c1", 1, 1, 2)),
            eveningExpanded = false,
            slotHeightDp = 60f,
            gapHeightDp = 20f
        )

        // 早于 08:00 → null
        assertNull(resolveTimelinePosition(NEUQ_TIME_SLOTS, 7 * 60 + 59, metricsFolded))

        // 08:00 整 → 第 1 节上沿 (0dp)
        val atStart = resolveTimelinePosition(NEUQ_TIME_SLOTS, 8 * 60, metricsFolded)
        assertNotNull(atStart)
        assertEquals(0f, atStart!!.yDp, 0.01f)
        assertEquals(0, atStart.activeSlotIndex)
        assertEquals("08:00", atStart.timeText)

        // 09:50（第 2 节 09:35 到第 3 节 10:05 普通 30 分钟课间）→ 贴在第 3 节上沿 (120dp)
        val shortBreak = resolveTimelinePosition(NEUQ_TIME_SLOTS, 9 * 60 + 50, metricsFolded)
        assertNotNull(shortBreak)
        assertEquals(120f, shortBreak!!.yDp, 0.01f)
        assertEquals(-1, shortBreak.activeSlotIndex)

        // 12:50（第 4 节 11:40 到第 5 节 14:00 午休 140 分钟中点）→ 午休分隔行中点 (240 + 10 = 250dp)
        val lunchMid = resolveTimelinePosition(NEUQ_TIME_SLOTS, 12 * 60 + 50, metricsFolded)
        assertNotNull(lunchMid)
        assertEquals(250f, lunchMid!!.yDp, 0.01f)
        assertEquals(-1, lunchMid.activeSlotIndex)

        // 折叠晚课且恰好到第 8 节结束 (17:40) → 贴在可见底部，activeSlotIndex == -1
        val atLastEnd = resolveTimelinePosition(NEUQ_TIME_SLOTS, 17 * 60 + 40, metricsFolded)
        assertNotNull(atLastEnd)
        assertEquals(metricsFolded.slotTopDp[7] + metricsFolded.slotHeightDp, atLastEnd!!.yDp, 0.01f)
        assertEquals(-1, atLastEnd.activeSlotIndex)

        // 折叠晚课且当前 18:00（已过第 8 节结束 17:40）→ null
        assertNull(resolveTimelinePosition(NEUQ_TIME_SLOTS, 18 * 60, metricsFolded))

        // 展开晚课时 19:00（第 9 节 18:40-19:25 走过 20/45）应有坐标且 activeSlotIndex == 8
        val metricsExpanded = buildGridRowMetrics(
            timeSlots = NEUQ_TIME_SLOTS,
            weekCourses = listOf(course("c1", 1, 1, 2)),
            eveningExpanded = true,
            slotHeightDp = 60f,
            gapHeightDp = 20f
        )
        val eveningPos = resolveTimelinePosition(NEUQ_TIME_SLOTS, 19 * 60, metricsExpanded)
        assertNotNull(eveningPos)
        assertEquals(8, eveningPos!!.activeSlotIndex)
        assertEquals(metricsExpanded.slotTopDp[8] + 60f * (20f / 45f), eveningPos.yDp, 0.1f)
    }
}
