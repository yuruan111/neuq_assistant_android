package com.yuruan.neuqassist.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicModelsAndParserTest {

    @Test
    fun filterSemestersByEnrollment_rejectsVirtualAndFuture_capsAt6Years() {
        val raw = listOf(
            AcademicSemester("99", "成绩认定", "成绩认定", "成绩认定", -1, 0),
            AcademicSemester("1", "2018-2019", "秋季", "2018-2019 秋季学期", 2018, 1),
            AcademicSemester("2", "2020-2021", "秋季", "2020-2021 秋季学期", 2020, 1),
            AcademicSemester("3", "2022-2023", "春季", "2022-2023 春季学期", 2022, 2),
            AcademicSemester("4", "2023-2024", "秋季", "2023-2024 秋季学期", 2023, 1),
            AcademicSemester("5", "2024-2025", "秋季", "2024-2025 秋季学期", 2024, 1),
            AcademicSemester("6", "2025-2026", "秋季", "2025-2026 秋季学期", 2025, 1),
            AcademicSemester("7", "2025-2026", "春季", "2025-2026 春季学期", 2025, 2),
            AcademicSemester("8", "2026-2027", "秋季", "2026-2027 秋季学期", 2026, 1),
            AcademicSemester("9", "2026-2027", "春季", "2026-2027 春季学期", 2026, 2),
            AcademicSemester("10", "2027-2028", "秋季", "2027-2028 秋季学期", 2027, 1)
        )
        // 当前时间为 2026 年 12 月 → currentTerm = (2026, 1)，入学 2022 级
        val filtered = AcademicCalculator.filterSemestersByEnrollment(raw, 2022, 2026, 12)
        val ids = filtered.map { it.id }
        assertEquals(listOf("8", "7", "6", "5", "4", "3"), ids)
        assertFalse("9" in ids) // 未来春季学期排除
        assertFalse("10" in ids) // 未来学年排除
        assertFalse("99" in ids) // 虚拟成绩认定排除
        assertFalse("2" in ids) // 早于入学年份排除

        // 多于 12 学期时上限为 12 学期（6 年）
        val many = (2015..2026).flatMap { y ->
            listOf(
                AcademicSemester("${y}a", "$y-${y + 1}", "秋季", "$y 秋", y, 1),
                AcademicSemester("${y}b", "$y-${y + 1}", "春季", "$y 春", y, 2)
            )
        }
        val capped = AcademicCalculator.filterSemestersByEnrollment(many, 2015, 2026, 12)
        assertEquals(12, capped.size)
        assertEquals("2026a", capped.first().id)
    }

    @Test
    fun classifyExamBatch_handlesGeneral_FuzzyCourseMatch_andDefaultSkip() {
        val enrolled = listOf("概率论与数理统计(01)", "大学物理（一）", "数字电子技术")

        assertEquals(
            BatchDecision.SKIP_DEFAULT,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("1", "期末考试", isDefault = true), enrolled)
        )
        assertEquals(
            BatchDecision.FETCH_GENERAL,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("2", "2026-2027学年第一学期补考"), enrolled)
        )
        assertEquals(
            BatchDecision.FETCH_GENERAL,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("3", "缓考"), enrolled)
        )
        // 含教务连续叠字错字：概率论数数理统计期末考试
        assertEquals(
            BatchDecision.FETCH_MATCHED,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("4", "概率论数数理统计期末考试"), enrolled)
        )
        // 子模块名称匹配主课：大学物理力学期末考试 -> 匹配 大学物理（一）
        assertEquals(
            BatchDecision.FETCH_MATCHED,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("5", "大学物理力学期末考试"), enrolled)
        )
        // 未选修的公共课跳过
        assertEquals(
            BatchDecision.SKIP_UNMATCHED,
            AcademicCalculator.classifyExamBatch(ExamBatchInfo("6", "大学化学期末考试"), enrolled)
        )
    }

    @Test
    fun parseHistoryGradesHtml_extractsGpaAndAllColumns() {
        val html = """
            <div><span>总平均绩点：3.68</span><span>校内专用绩点：3.74</span></div>
            <table class="gridtable">
              <thead>
                <tr>
                  <th>学年学期</th><th>课程代码</th><th>课程序号</th><th>课程名称</th>
                  <th>课程类别</th><th>是否选修</th><th>学分</th><th>总评成绩</th>
                  <th>补考加权总成绩</th><th>最终</th><th>绩点</th><th>考试情况</th><th>备注</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>2025-2026 秋季</td><td>CS101</td><td>CS101.01</td><td>数据结构</td>
                  <td>学科基础</td><td>否</td><td>3.5</td><td>91</td><td></td><td>91</td><td>4.1</td><td>正常</td><td></td>
                </tr>
                <tr>
                  <td>2025-2026 秋季</td><td>MA102</td><td>MA102.03</td><td>高等数学(上)</td>
                  <td>公共基础</td><td>否</td><td>5</td><td>54</td><td>60</td><td>60</td><td>1.0</td><td>补考</td><td>已过</td>
                </tr>
              </tbody>
            </table>
        """.trimIndent()

        val parsed = AcademicParser.parseHistoryGradesHtml(html)
        assertEquals("3.68", parsed.officialGpa)
        assertEquals("3.74", parsed.campusGpa)
        assertEquals(2, parsed.grades.size)
        assertEquals("数据结构", parsed.grades[0].courseName)
        assertEquals(3.5, parsed.grades[0].credits, 0.001)
        assertEquals("60", parsed.grades[1].makeupWeightedScore)

        val stats = AcademicCalculator.computeGradeStats(parsed.grades)
        assertEquals(2, stats.count)
        assertEquals(8.5, stats.totalCredits, 0.001)
        assertEquals(8.5, stats.passedCredits, 0.001)
        assertEquals(1, stats.retakeCount)
    }

    @Test
    fun parseOtherExamHtml_parsesGradesAndSignUps() {
        val html = """
            <h3>资格考试成绩</h3>
            <table class="gridtable">
              <tr><th>科目名称</th><th>成绩</th><th>是否通过</th><th>学年度学期</th></tr>
              <tr><td>大学英语四级</td><td>586</td><td>是</td><td>2024-2025 春季</td></tr>
            </table>
            <h3>资格考试报名记录</h3>
            <table class="gridtable">
              <tr><th>科目名称</th><th>学年度学期</th><th>报名状态</th><th>考试日期</th><th>备注</th></tr>
              <tr><td>大学英语六级</td><td>2026-2027 秋季</td><td>已缴费</td><td>2026-12-12</td><td>准考证号略</td></tr>
            </table>
        """.trimIndent()

        val res = AcademicParser.parseOtherExamHtml(html)
        assertEquals(1, res.grades.size)
        assertEquals("大学英语四级", res.grades[0].subjectName)
        assertEquals("586", res.grades[0].score)
        assertEquals(1, res.signUps.size)
        assertEquals("大学英语六级", res.signUps[0].subjectName)
        assertEquals("2026-12-12", res.signUps[0].examDate)
    }

    @Test
    fun parseExamEntryAndBatchAndCalendar_handlesAllFields() {
        val entryHtml = """
            <div id="semesterBar123456Semester" class="calendar-bar"><span class="calendar-text">2026-2027 秋季学期</span></div>
            <script>var params = {"semester.id": "282"};</script>
            <select id="examBatchId" name="examBatch.id">
              <option value="901" selected="selected">期末考试</option>
              <option value="902">高等数学期末考试</option>
            </select>
            <table class="gridtable">
              <tr><th>课程序号</th><th>课程名称</th><th>考试类型</th><th>考试时间</th><th>考试地点</th><th>座位号</th><th>考试情况</th><th>其它说明</th></tr>
              <tr><td>EE201.01</td><td>数字电子技术</td><td>期末考试</td><td>2026-12-20(09:00-11:00)</td><td>工学馆326</td><td>18</td><td>正常</td><td>带无存储计算器</td></tr>
            </table>
            <div>学期上课列表</div>
            <table class="gridtable">
              <tr><th>课程序号</th><th>课程名称</th><th>学分</th></tr>
              <tr><td>MA101.01</td><td>高等数学(上)</td><td>5</td></tr>
              <tr><td>EE201.01</td><td>数字电子技术</td><td>3</td></tr>
            </table>
        """.trimIndent()

        val entry = AcademicParser.parseExamEntryHtml(entryHtml)
        assertEquals("semesterBar123456Semester", entry.tagId)
        assertEquals("282", entry.currentSemesterId)
        assertEquals(2, entry.batches.size)
        assertEquals("901", entry.defaultBatchId)
        assertEquals(1, entry.defaultExams.size)
        assertEquals("2026-12-20", entry.defaultExams[0].examDate)
        assertEquals("09:00-11:00", entry.defaultExams[0].examTime)
        assertEquals("工学馆326", entry.defaultExams[0].room)
        assertTrue(entry.enrolledCourses.contains("高等数学(上)"))

        val batchHtml = """
            <table class="gridtable">
              <tr><th>课程序号</th><th>课程名称</th><th>考试时间</th><th>考试地点</th><th>座位号</th></tr>
              <tr><td>MA101.01</td><td>高等数学(上)</td><td>2026-12-22 14:00~16:00</td><td>地点未安排</td><td></td></tr>
            </table>
        """.trimIndent()
        val batchRows = AcademicParser.parseExamBatchTableHtml(batchHtml, "282", "2026-2027 秋季学期", "902", "高等数学期末考试")
        assertEquals(1, batchRows.size)
        assertEquals("2026-12-22", batchRows[0].examDate)
        assertEquals("14:00-16:00", batchRows[0].examTime)
        assertEquals("地点未安排", batchRows[0].room)

        val calJson = """{"semesters":{"y0":[{"id":282,"schoolYear":"2026-2027","name":"秋季"},{"id":281,"schoolYear":"2025-2026","name":"春季"}]}}"""
        val sems = AcademicParser.parseSemesterCalendarJson(calJson)
        assertEquals(2, sems.size)
        assertEquals(2026, sems[0].startYear)
        assertEquals(1, sems[0].termIndex)
    }

    @Test
    fun detectRateLimitAndSessionExpired_worksCorrectly() {
        assertTrue(AcademicParser.detectRateLimit(483, ""))
        assertTrue(AcademicParser.detectRateLimit(429, ""))
        assertTrue(AcademicParser.detectRateLimit(200, "提示：请不要过快点击！"))
        assertFalse(AcademicParser.detectRateLimit(200, "<table>正常</table>"))

        assertTrue(AcademicParser.detectSessionExpired(200, "https://vpn.neuq.edu.cn/eams/homeExt.action", "您的会话已经被过期"))
        assertTrue(AcademicParser.detectSessionExpired(200, "https://vpn.neuq.edu.cn/do-login", ""))
        assertFalse(AcademicParser.detectSessionExpired(200, "http://jwxt.neuq.edu.cn/eams/stdExamTable.action", "<table></table>"))
    }

    @Test
    fun localStoreJsonRoundTrip_andCorruptedFallback() {
        val orig = AcademicLocalData(
            accountTag = "abcdef1234567890",
            gradesUpdatedAt = 1700000000000L,
            officialGpa = "3.85",
            campusGpa = "3.92",
            grades = listOf(GradeRecord(semester = "2025-2026 秋季", courseName = "信号与系统", credits = 4.0, finalScore = "88", gpa = "3.8")),
            customExams = listOf(CustomExamItem(id = "c1", name = "六级口语", category = "校外等级", examDate = "2026-11-28", examTime = "14:00-16:00", note = "带身份证")),
            examNotes = listOf(ExamNoteItem(key = "282|EE201.01|期末考试", note = "带计算器", updatedAt = 123L))
        )
        val json = AcademicLocalStore.toJsonString(orig)
        val decoded = AcademicLocalStore.fromJsonString(json)
        assertEquals(orig.accountTag, decoded.accountTag)
        assertEquals(orig.officialGpa, decoded.officialGpa)
        assertEquals(orig.grades, decoded.grades)
        assertEquals(orig.customExams, decoded.customExams)
        assertEquals(orig.examNotes, decoded.examNotes)

        val fallback = AcademicLocalStore.fromJsonString("{not valid json")
        assertEquals(0, fallback.grades.size)
        assertNotEquals(-1, fallback.schemaVersion)
    }
}
