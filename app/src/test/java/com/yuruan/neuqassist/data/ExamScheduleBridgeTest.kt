package com.yuruan.neuqassist.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExamScheduleBridgeTest {

    private fun dateOf(y: Int, m: Int, d: Int): java.util.Date =
        Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }.time

    @Test
    fun mapTimeRangeToSections_mapsNeuqSlotsAccurately() {
        assertEquals(2 to 4, ExamScheduleBridge.mapTimeRangeToSections("09:00-11:00", NEUQ_TIME_SLOTS))
        assertEquals(5 to 6, ExamScheduleBridge.mapTimeRangeToSections("14:00-16:00", NEUQ_TIME_SLOTS))
        assertEquals(9 to 11, ExamScheduleBridge.mapTimeRangeToSections("19:00-21:00", NEUQ_TIME_SLOTS))
    }

    @Test
    fun computeScheduleDraft_computesWeekDayAndOutOfRange() {
        val termStart = dateOf(2026, 8, 31) // 第 1 周周一

        // 第 2 周周三：2026-09-09
        val inRangeExam = UnifiedExamItem(
            id = "exam-test1",
            isCustom = false,
            name = "微机原理",
            category = "期末考试",
            examDate = "2026-09-09",
            examTime = "09:00-11:00",
            room = "地点未安排"
        )
        val draft1 = ExamScheduleBridge.computeScheduleDraft(inRangeExam, termStart, NEUQ_TIME_SLOTS, emptyList())
        assertFalse(draft1.outOfRange)
        assertEquals(2, draft1.rawWeek)
        assertEquals(listOf(2), draft1.course.weeks)
        assertEquals(3, draft1.course.day)
        assertEquals(2, draft1.course.startSection)
        assertEquals(4, draft1.course.endSection)
        assertEquals("【考试】微机原理", draft1.course.name)
        assertEquals("考场待定", draft1.course.position)

        // 越界：第 22 周（超出 1..20）
        val outExam = inRangeExam.copy(id = "exam-test2", examDate = "2027-01-27", room = "工学馆304", seat = "12")
        val draft2 = ExamScheduleBridge.computeScheduleDraft(outExam, termStart, NEUQ_TIME_SLOTS, emptyList())
        assertTrue(draft2.outOfRange)
        assertEquals(22, draft2.rawWeek)
        assertEquals("工学馆304 12座", draft2.course.position)
        assertTrue(draft2.course.remark.contains("工学馆304 12座"))
    }

    @Test
    fun resolveSyncState_detectsNeedsUpdate_conflicts_andDeterministicDedupe() {
        val termStart = dateOf(2026, 8, 31)
        val noteKey = AcademicCalculator.stableExamNoteKey("282", "EE101.01", "数字电子技术", "期末考试")
        val examId = ExamScheduleBridge.examCourseIdForEams(noteKey)

        // 稳定备注主键不包含日期/考场
        val keyAfterReschedule = AcademicCalculator.stableExamNoteKey("282", "EE101.01", "数字电子技术", "期末考试")
        assertEquals(noteKey, keyAfterReschedule)

        val examInitial = UnifiedExamItem(
            id = examId,
            isCustom = false,
            semesterId = "282",
            courseNo = "EE101.01",
            name = "数字电子技术",
            category = "期末考试",
            examDate = "2026-09-09",
            examTime = "14:00-16:00",
            room = "地点未安排",
            noteKey = noteKey
        )
        val initialCourse = ExamScheduleBridge.computeScheduleDraft(examInitial, termStart, NEUQ_TIME_SLOTS, emptyList()).course
        val otherCourse = CourseItem(
            id = "c-math",
            name = "高等数学",
            teacher = "张老师",
            position = "工学馆201",
            day = 3,
            startSection = 5,
            endSection = 6,
            colorIndex = 1,
            weeks = listOf(2)
        )
        val schedule = listOf(otherCourse, initialCourse)

        assertEquals(ExamSyncState.UP_TO_DATE, ExamScheduleBridge.resolveExamSyncState(examInitial, termStart, NEUQ_TIME_SLOTS, schedule))

        // 教务公布真实考场座位 + 用户新增备注 -> 自动检测为 NEEDS_UPDATE，且合并时原地更新不重复插入
        val examUpdated = examInitial.copy(room = "综合楼1102", seat = "05", userNote = "带计算器")
        assertEquals(ExamSyncState.NEEDS_UPDATE, ExamScheduleBridge.resolveExamSyncState(examUpdated, termStart, NEUQ_TIME_SLOTS, schedule))

        val updatedDraft = ExamScheduleBridge.computeScheduleDraft(examUpdated, termStart, NEUQ_TIME_SLOTS, schedule)
        assertEquals(listOf("高等数学"), updatedDraft.conflicts)

        val merged = ExamScheduleBridge.mergeExamCourses(schedule, listOf(updatedDraft.course))
        assertEquals(2, merged.size) // 确定性 ID 原地覆盖
        assertEquals("综合楼1102 05座", merged.first { it.id == examId }.position)

        val cleaned = ExamScheduleBridge.removeAllExamCourses(merged)
        assertEquals(1, cleaned.size)
        assertEquals("c-math", cleaned.first().id)
    }
}
