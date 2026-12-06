package com.yuruan.neuqassist.data

import java.security.MessageDigest
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * 考试日程 → 课程表桥接工具（纯 Kotlin，供 JVM 单测覆盖）。
 *
 * 职责：
 * - 将教务拉取的考试与用户自定义考试统一为 UnifiedExamItem
 * - 根据 termStartDate（周一归一化）与 customTimeSlots 自动换算周次、星期与重叠节次
 * - 越界保护（超出 1~20 周标黄警告，不静默硬塞）
 * - 生成确定性 CourseItem ID（exam-${examKey}），防重复、支持「课表待更新」精准感知与冲突提醒
 */

enum class ExamSyncState {
    NOT_ADDED,
    UP_TO_DATE,
    NEEDS_UPDATE
}

data class UnifiedExamItem(
    val id: String,
    val isCustom: Boolean,
    val customId: String = "",
    val semesterId: String = "",
    val semesterLabel: String = "",
    val batchName: String = "",
    val courseNo: String = "",
    val name: String,
    val category: String = "",
    val examDate: String = "",
    val examTime: String = "",
    val rawDateTime: String = "",
    val room: String = "",
    val seat: String = "",
    val status: String = "",
    val otherNote: String = "",
    val userNote: String = "",
    val noteKey: String = ""
)

data class ExamScheduleDraft(
    val course: CourseItem,
    val rawWeek: Int,
    val hasValidDate: Boolean,
    val outOfRange: Boolean,
    val conflicts: List<String>
)

object ExamScheduleBridge {

    private val DATE_RE = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val TIME_PAIR_RE = Regex("(\\d{2}:\\d{2})\\s*[-~～至到—]\\s*(\\d{2}:\\d{2})")

    /** 确定性考试 ID（教务考试：基于稳定备注键生成固定短哈希） */
    fun examCourseIdForEams(noteKey: String): String =
        "exam-${shortHash(noteKey)}"

    /** 确定性考试 ID（自定义考试） */
    fun examCourseIdForCustom(customId: String): String =
        "exam-custom-$customId"

    private fun shortHash(raw: String): String = try {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(12)
        for (i in 0 until 6) {
            val b = digest[i].toInt() and 0xFF
            if (b < 16) sb.append('0')
            sb.append(b.toString(16))
        }
        sb.toString()
    } catch (_: Exception) {
        raw.hashCode().toUInt().toString(16)
    }

    /** 合并教务考试与自定义考试（按日期升序，无日期放后） */
    fun buildUnifiedExams(
        termCache: SemesterExamCache?,
        customExams: List<CustomExamItem>,
        notes: List<ExamNoteItem>,
        selectedSemesterLabel: String = ""
    ): List<UnifiedExamItem> {
        val noteMap = notes.associateBy { it.key }
        val result = mutableListOf<UnifiedExamItem>()

        if (termCache != null) {
            for (ex in termCache.exams) {
                val nKey = AcademicCalculator.stableExamNoteKey(
                    semesterId = ex.semesterId,
                    courseNo = ex.courseNo,
                    courseName = ex.courseName,
                    examCategory = ex.examCategory
                )
                val userNote = noteMap[nKey]?.note ?: ""
                result.add(
                    UnifiedExamItem(
                        id = examCourseIdForEams(nKey),
                        isCustom = false,
                        semesterId = ex.semesterId,
                        semesterLabel = ex.semesterName.ifEmpty { termCache.semesterName },
                        batchName = ex.batchName,
                        courseNo = ex.courseNo,
                        name = ex.courseName,
                        category = ex.examCategory.ifEmpty { ex.batchName },
                        examDate = ex.examDate,
                        examTime = ex.examTime,
                        rawDateTime = ex.rawDateTime,
                        room = ex.room,
                        seat = ex.seat,
                        status = ex.status,
                        otherNote = ex.otherNote,
                        userNote = userNote,
                        noteKey = nKey
                    )
                )
            }
        }

        for (c in customExams) {
            val matchesSem = selectedSemesterLabel.isEmpty() ||
                c.semesterLabel.isEmpty() ||
                semesterMatch(selectedSemesterLabel, c.semesterLabel)
            if (!matchesSem) continue
            result.add(
                UnifiedExamItem(
                    id = examCourseIdForCustom(c.id),
                    isCustom = true,
                    customId = c.id,
                    semesterLabel = c.semesterLabel,
                    name = c.name,
                    category = c.category,
                    examDate = c.examDate,
                    examTime = c.examTime,
                    rawDateTime = listOf(c.examDate, c.examTime).filter { it.isNotEmpty() }.joinToString(" "),
                    room = c.room,
                    seat = c.seat,
                    userNote = c.note
                )
            )
        }

        return result.sortedWith(
            compareBy<UnifiedExamItem>(
                { it.examDate.isEmpty() },
                { it.examDate },
                { it.examTime.ifEmpty { "99:99" } },
                { it.name }
            )
        )
    }

    private fun semesterMatch(a: String, b: String): Boolean {
        val pa = AcademicCalculator.parseSemesterLabelStartAndTerm(a)
        val pb = AcademicCalculator.parseSemesterLabelStartAndTerm(b)
        if (pa != null && pb != null && pa.second in 1..2 && pb.second in 1..2) {
            return pa == pb
        }
        return a.trim() == b.trim()
    }

    /** 格式化考场地点（"地点未安排" -> "考场待定"，有座位号拼接座位） */
    fun formatExamPosition(room: String, seat: String): String {
        val r = room.trim()
        val s = seat.trim()
        val baseRoom = if (r.isEmpty() || r.contains("未安排") || r.contains("待定")) {
            "考场待定"
        } else {
            r
        }
        if (s.isEmpty() || s.contains("未安排") || s == "-") return baseRoom
        val seatText = if (s.endsWith("座")) s else "${s}座"
        return "$baseRoom $seatText"
    }

    /** 无损格式化考试信息写入 CourseItem.remark */
    fun formatExamRemark(exam: UnifiedExamItem): String {
        val lines = mutableListOf<String>()
        val datePart = exam.examDate.ifEmpty { "" }
        val timePart = exam.examTime.ifEmpty { "" }
        val timeDisplay = when {
            datePart.isNotEmpty() && timePart.isNotEmpty() -> "$datePart $timePart"
            exam.rawDateTime.isNotEmpty() -> exam.rawDateTime
            else -> "时间待定"
        }
        lines.add("考试时间：$timeDisplay")
        if (exam.category.isNotEmpty()) lines.add("考试类别：${exam.category}")
        lines.add("考场座位：${formatExamPosition(exam.room, exam.seat)}")
        if (exam.status.isNotEmpty()) lines.add("考试情况：${exam.status}")
        if (exam.otherNote.isNotEmpty()) lines.add("教务说明：${exam.otherNote}")
        if (exam.userNote.isNotEmpty()) lines.add("备注：${exam.userNote}")
        return lines.joinToString("\n")
    }

    /** 解析 YYYY-MM-DD 与学期周一基准，返回 Pair(rawWeek, dayOfWeek 1..7) */
    fun resolveWeekAndDay(examDate: String, termStartDate: Date): Pair<Int, Int>? {
        val m = DATE_RE.find(examDate.trim()) ?: return null
        val y = m.groupValues[1].toIntOrNull() ?: return null
        val mo = m.groupValues[2].toIntOrNull() ?: return null
        val d = m.groupValues[3].toIntOrNull() ?: return null
        if (mo !in 1..12 || d !in 1..31) return null

        val termMonday = ScheduleViewUtil.mondayOf(termStartDate)
        val termCal = Calendar.getInstance().apply { time = termMonday }
        val ty = termCal.get(Calendar.YEAR)
        val tm = termCal.get(Calendar.MONTH) + 1
        val td = termCal.get(Calendar.DAY_OF_MONTH)

        val utc = TimeZone.getTimeZone("UTC")
        val examUtc = Calendar.getInstance(utc).apply {
            clear()
            set(y, mo - 1, d, 0, 0, 0)
        }.timeInMillis
        val termUtc = Calendar.getInstance(utc).apply {
            clear()
            set(ty, tm - 1, td, 0, 0, 0)
        }.timeInMillis

        val diffDays = Math.round((examUtc - termUtc) / 86400000.0).toInt()
        val rawWeek = Math.floorDiv(diffDays, 7) + 1
        val day = Math.floorMod(diffDays, 7) + 1
        return rawWeek to day
    }

    /** 按时间区间重叠精确映射起止节次（如 09:00~11:00 -> 第 2~4 节，14:00~16:00 -> 第 5~6 节，19:00~21:00 -> 第 9~11 节） */
    fun mapTimeRangeToSections(examTime: String, timeSlots: List<TimeSlot>): Pair<Int, Int> {
        val slots = timeSlots.ifEmpty { NEUQ_TIME_SLOTS }
        val m = TIME_PAIR_RE.find(examTime.trim()) ?: return 1 to minOf(2, slots.size)
        val startMin = ScheduleViewUtil.toMinutes(m.groupValues[1])
        val endMin = ScheduleViewUtil.toMinutes(m.groupValues[2])
        if (startMin < 0 || endMin <= startMin) return 1 to minOf(2, slots.size)

        var firstOverlap = -1
        var lastOverlap = -1
        for (i in slots.indices) {
            val sMin = ScheduleViewUtil.toMinutes(slots[i].startTime)
            val eMin = ScheduleViewUtil.toMinutes(slots[i].endTime)
            if (sMin < 0 || eMin <= sMin) continue
            if (sMin < endMin && eMin > startMin) {
                if (firstOverlap < 0) firstOverlap = i + 1
                lastOverlap = i + 1
            }
        }
        if (firstOverlap > 0 && lastOverlap >= firstOverlap) {
            return firstOverlap to lastOverlap
        }
        // 完全落在课间或超界：取距离中点最近的节次
        val mid = (startMin + endMin) / 2
        var bestIdx = 0
        var bestDist = Int.MAX_VALUE
        for (i in slots.indices) {
            val sMin = ScheduleViewUtil.toMinutes(slots[i].startTime)
            val eMin = ScheduleViewUtil.toMinutes(slots[i].endTime)
            if (sMin < 0 || eMin <= sMin) continue
            val slotMid = (sMin + eMin) / 2
            val dist = kotlin.math.abs(slotMid - mid)
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = i
            }
        }
        return (bestIdx + 1) to (bestIdx + 1)
    }

    /** 构造加入/更新课表的草案（含越界标志与冲突课程名列表） */
    fun computeScheduleDraft(
        exam: UnifiedExamItem,
        termStartDate: Date,
        timeSlots: List<TimeSlot>,
        existingCourses: List<CourseItem>
    ): ExamScheduleDraft {
        val wd = resolveWeekAndDay(exam.examDate, termStartDate)
        val hasValidDate = wd != null
        val rawWeek = wd?.first ?: 1
        val outOfRange = hasValidDate && rawWeek !in 1..ScheduleViewUtil.MAX_WEEK
        val week = rawWeek.coerceIn(1, ScheduleViewUtil.MAX_WEEK)
        val day = wd?.second ?: 1

        val (startSec, endSec) = mapTimeRangeToSections(exam.examTime, timeSlots)
        val existing = existingCourses.firstOrNull { it.id == exam.id }
        val title = if (exam.name.startsWith("【考试】")) exam.name else "【考试】${exam.name}"
        val course = CourseItem(
            id = exam.id,
            name = title,
            teacher = exam.category,
            position = formatExamPosition(exam.room, exam.seat),
            day = day,
            startSection = startSec,
            endSection = maxOf(startSec, endSec),
            colorIndex = existing?.colorIndex ?: 7,
            weeks = listOf(week),
            remark = formatExamRemark(exam)
        )
        val conflicts = detectConflicts(course, existingCourses)
        return ExamScheduleDraft(
            course = course,
            rawWeek = rawWeek,
            hasValidDate = hasValidDate,
            outOfRange = outOfRange,
            conflicts = conflicts
        )
    }

    /** 检测同周同天节次重叠的其他课程/考试（排除自身 ID） */
    fun detectConflicts(
        candidate: CourseItem,
        existingCourses: List<CourseItem>
    ): List<String> {
        val weekSet = candidate.weeks.toHashSet()
        return existingCourses
            .asSequence()
            .filter { other ->
                other.id != candidate.id &&
                    other.day == candidate.day &&
                    other.weeks.any { it in weekSet } &&
                    other.startSection <= candidate.endSection &&
                    other.endSection >= candidate.startSection
            }
            .map { it.name }
            .distinct()
            .toList()
    }

    /** 判断某场考试与当前课表中的同步状态（用于「课表待更新」自动高亮） */
    fun resolveExamSyncState(
        exam: UnifiedExamItem,
        termStartDate: Date,
        timeSlots: List<TimeSlot>,
        existingCourses: List<CourseItem>
    ): ExamSyncState {
        val existing = existingCourses.firstOrNull { it.id == exam.id } ?: return ExamSyncState.NOT_ADDED
        val draft = computeScheduleDraft(exam, termStartDate, timeSlots, existingCourses)
        val target = draft.course
        val metadataChanged = existing.position != target.position ||
            existing.remark != target.remark ||
            existing.name != target.name
        val scheduleChanged = !draft.outOfRange && draft.hasValidDate && (
            existing.day != target.day ||
                existing.startSection != target.startSection ||
                existing.endSection != target.endSection ||
                existing.weeks != target.weeks
            )
        return if (metadataChanged || scheduleChanged) {
            ExamSyncState.NEEDS_UPDATE
        } else {
            ExamSyncState.UP_TO_DATE
        }
    }

    /** 筛选当前已加入课表但内容待更新的考试列表 */
    fun findPendingUpdateDrafts(
        exams: List<UnifiedExamItem>,
        termStartDate: Date,
        timeSlots: List<TimeSlot>,
        existingCourses: List<CourseItem>
    ): List<ExamScheduleDraft> = exams.mapNotNull { ex ->
        if (resolveExamSyncState(ex, termStartDate, timeSlots, existingCourses) == ExamSyncState.NEEDS_UPDATE) {
            computeScheduleDraft(ex, termStartDate, timeSlots, existingCourses)
        } else {
            null
        }
    }

    /** 批量写入或更新考试课程，返回新的课程表列表（确定性 ID 防重复） */
    fun mergeExamCourses(
        existingCourses: List<CourseItem>,
        toUpsert: List<CourseItem>
    ): List<CourseItem> {
        val list = existingCourses.toMutableList()
        for (c in toUpsert) {
            val idx = list.indexOfFirst { it.id == c.id }
            if (idx >= 0) {
                list[idx] = c
            } else {
                list.add(c)
            }
        }
        return list
    }

    /** 移除所有由生活服务添加的考试课程（id 以 "exam-" 开头） */
    fun removeAllExamCourses(existingCourses: List<CourseItem>): List<CourseItem> =
        existingCourses.filterNot { it.id.startsWith("exam-") }
}
