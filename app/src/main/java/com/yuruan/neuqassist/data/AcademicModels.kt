package com.yuruan.neuqassist.data

import java.security.MessageDigest
import java.util.Calendar

/**
 * 生活服务（成绩 / 校外考试 / 考试安排）强类型数据模型与纯计算工具。
 *
 * 全部计算逻辑保持零 Android UI/Context 依赖，供 JVM 单元测试直接覆盖：
 * - 入学年份区间裁剪与学期筛选（防全量扫 50+ 学期）
 * - 三层考试批次过滤（通用批次 + 学期上课列表模糊匹配 + 手动兜底）
 * - 稳定考试备注主键（不含日期/考场，改期或补考场后不丢失）
 * - 本地成绩统计、评分分级与脱敏账号指纹计算
 */

data class GradeRecord(
    val semester: String,
    val courseCode: String = "",
    val courseNo: String = "",
    val courseName: String,
    val courseCategory: String = "",
    val isElective: String = "",
    val credits: Double = 0.0,
    val creditsText: String = "",
    val regularScore: String = "",
    val makeupWeightedScore: String = "",
    val finalScore: String = "",
    val gpa: String = "",
    val examStatus: String = "",
    val remark: String = ""
)

data class OtherExamGrade(
    val subjectName: String,
    val score: String,
    val passed: String,
    val semester: String
)

data class OtherExamSignUp(
    val subjectName: String,
    val semester: String,
    val status: String,
    val examDate: String = "",
    val remark: String = ""
)

data class AcademicSemester(
    val id: String,
    val schoolYear: String,
    val termName: String,
    val displayName: String,
    val startYear: Int,
    val termIndex: Int // 1=秋季/第一学期, 2=春季/第二学期
)

data class ExamBatchInfo(
    val id: String,
    val name: String,
    val fetched: Boolean = false,
    val autoSkipped: Boolean = false,
    val isDefault: Boolean = false
)

data class EamsExamRecord(
    val semesterId: String,
    val semesterName: String,
    val batchId: String,
    val batchName: String,
    val courseNo: String = "",
    val courseName: String,
    val examCategory: String = "",
    val examDate: String = "",
    val examTime: String = "",
    val rawDateTime: String = "",
    val room: String = "",
    val seat: String = "",
    val status: String = "",
    val otherNote: String = ""
)

data class SemesterExamCache(
    val semesterId: String,
    val semesterName: String,
    val sealed: Boolean = false,
    val updatedAt: Long = 0L,
    val enrolledCourses: List<String> = emptyList(),
    val batches: List<ExamBatchInfo> = emptyList(),
    val exams: List<EamsExamRecord> = emptyList()
)

data class CustomExamItem(
    val id: String,
    val name: String,
    val category: String = "自定义考试",
    val semesterLabel: String = "",
    val examDate: String = "",
    val examTime: String = "",
    val room: String = "",
    val seat: String = "",
    val note: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ExamNoteItem(
    val key: String,
    val note: String,
    val updatedAt: Long = 0L
)

data class AcademicLocalData(
    val schemaVersion: Int = 1,
    val accountTag: String = "",
    val gradesUpdatedAt: Long = 0L,
    val otherExamsUpdatedAt: Long = 0L,
    val semesterCalendarUpdatedAt: Long = 0L,
    val officialGpa: String = "",
    val campusGpa: String = "",
    val grades: List<GradeRecord> = emptyList(),
    val otherExamGrades: List<OtherExamGrade> = emptyList(),
    val otherExamSignUps: List<OtherExamSignUp> = emptyList(),
    val semesters: List<AcademicSemester> = emptyList(),
    val examTerms: List<SemesterExamCache> = emptyList(),
    val customExams: List<CustomExamItem> = emptyList(),
    val examNotes: List<ExamNoteItem> = emptyList()
)

data class GradeStats(
    val count: Int,
    val totalCredits: Double,
    val passedCredits: Double,
    val estimatedGpa: Double?,
    val retakeCount: Int
)

enum class ScoreTier { EXCELLENT, PASS, FAIL, NEUTRAL }

enum class BatchDecision { SKIP_DEFAULT, FETCH_GENERAL, FETCH_MATCHED, SKIP_UNMATCHED }

object AcademicCalculator {

    private val SCHOOL_YEAR_RE = Regex("^(\\d{4})\\s*[-－~—/]\\s*(\\d{4})$")
    private val DATE_IN_TEXT_RE = Regex("(\\d{4})[-/.年](\\d{1,2})[-/.月](\\d{1,2})日?")
    private val TIME_RANGE_RE = Regex("(\\d{1,2}:\\d{2})\\s*[-~～至到—]\\s*(\\d{1,2}:\\d{2})")
    private val SEMESTER_PREFIX_YEAR_RE = Regex("(\\d{4})\\s*[-－~—/]\\s*\\d{4}")

    /** 30 天学期日历缓存 TTL（ms） */
    const val SEMESTER_CALENDAR_TTL_MS: Long = 30L * 24L * 3600L * 1000L

    /** 10 分钟隐形 WebView 预热 TTL（ms） */
    const val EAMS_WARM_TTL_MS: Long = 10L * 60L * 1000L

    /** 限流熔断冷却时长（60 秒） */
    const val RATE_LIMIT_COOLDOWN_MS: Long = 60L * 1000L

    /** 历史补齐在 WebVPN 模式下的分段阈值（每 12 次暂停一次） */
    const val WEBVPN_BACKFILL_SEGMENT_LIMIT: Int = 12

    /** 校内直连节流区间（ms） */
    const val EAMS_MIN_DELAY_MS: Long = 3500L
    const val EAMS_MAX_DELAY_MS: Long = 5000L

    /** 校外 WebVPN 节流区间（ms） */
    const val WEBVPN_MIN_DELAY_MS: Long = 5000L
    const val WEBVPN_MAX_DELAY_MS: Long = 6500L

    /** 最大支持学年数（6 年 = 12 学期） */
    const val MAX_FILTERED_SEMESTERS: Int = 12

    /** 稳定教务考试备注主键（不含日期与考场，改期或补考场后不丢失） */
    fun stableExamNoteKey(
        semesterId: String,
        courseNo: String,
        courseName: String,
        examCategory: String
    ): String {
        val courseKey = courseNo.trim().ifEmpty { courseName.trim() }
        return "${semesterId.trim()}|$courseKey|${examCategory.trim()}"
    }

    /** 脱敏账号指纹（SHA-256 前 16 位十六进制，不存明文学号/姓名） */
    fun hashAccountTag(rawIdentifier: String): String {
        val clean = rawIdentifier.trim()
        if (clean.isEmpty()) return ""
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(clean.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(16)
            for (i in 0 until minOf(8, digest.size)) {
                val b = digest[i].toInt() and 0xFF
                if (b < 16) sb.append('0')
                sb.append(b.toString(16))
            }
            sb.toString()
        } catch (_: Exception) {
            clean.hashCode().toUInt().toString(16)
        }
    }

    /** 解析 YYYY-YYYY 学年起始年份；虚拟项（如 "成绩认定"）返回 -1 */
    fun parseSchoolYearStart(schoolYear: String): Int {
        val m = SCHOOL_YEAR_RE.find(schoolYear.trim()) ?: return -1
        val start = m.groupValues[1].toIntOrNull() ?: return -1
        val end = m.groupValues[2].toIntOrNull() ?: return -1
        if (start !in 2000..2100 || end !in start..(start + 2)) return -1
        return start
    }

    /**
     * 推算当前学年与学期序号（1=秋季/第一学期，2=春季/第二学期）。
     * - 8~12 月：当年秋季 (year, 1)
     * - 1 月：上一年秋季 (year - 1, 1)
     * - 2~7 月：上一年春季 (year - 1, 2)
     */
    fun currentAcademicTerm(year: Int, month: Int): Pair<Int, Int> = when {
        month >= 8 -> year to 1
        month == 1 -> (year - 1) to 1
        else -> (year - 1) to 2
    }

    /** 获取当前（本机/北京日历）年与月（1..12） */
    fun currentYearAndMonth(cal: Calendar = Calendar.getInstance()): Pair<Int, Int> =
        cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)

    /** 判断学期是否严格早于当前学年学期（已完成历史学期可封存） */
    fun isHistoricalSemester(
        sem: AcademicSemester,
        nowYear: Int,
        nowMonth: Int
    ): Boolean {
        if (sem.startYear <= 0 || sem.termIndex !in 1..2) return false
        val (curStart, curTerm) = currentAcademicTerm(nowYear, nowMonth)
        return sem.startYear < curStart || (sem.startYear == curStart && sem.termIndex < curTerm)
    }

    /**
     * 入学年份区间裁剪（第 1 重减负）：
     * 仅保留 [enrollmentYear 秋季, currentYear currentTerm] 范围内的合法学年学期，
     * 过滤掉虚拟项与未来学期，上限最多 6 年（12 学期），按时间倒序返回。
     */
    fun filterSemestersByEnrollment(
        semesters: List<AcademicSemester>,
        enrollmentYear: Int,
        nowYear: Int,
        nowMonth: Int
    ): List<AcademicSemester> {
        val (curStart, curTerm) = currentAcademicTerm(nowYear, nowMonth)
        val minStartYear = if (enrollmentYear in 2005..2030) {
            enrollmentYear
        } else {
            curStart - 5
        }
        return semesters
            .asSequence()
            .filter { sem ->
                sem.id.isNotBlank() &&
                    sem.startYear >= minStartYear &&
                    sem.termIndex in 1..2 &&
                    (sem.startYear < curStart || (sem.startYear == curStart && sem.termIndex <= curTerm))
            }
            .distinctBy { it.id }
            .sortedWith(compareByDescending<AcademicSemester> { it.startYear }.thenByDescending { it.termIndex })
            .take(MAX_FILTERED_SEMESTERS)
            .toList()
    }

    /** 根据入学年份推导年级标签（如 "大一上".."大六下"）；超范围返回空串 */
    fun gradeTagForSemester(startYear: Int, termIndex: Int, enrollmentYear: Int): String {
        if (enrollmentYear !in 2005..2030 || startYear < enrollmentYear || termIndex !in 1..2) return ""
        val gradeIdx = startYear - enrollmentYear
        val prefixes = arrayOf("大一", "大二", "大三", "大四", "大五", "大六")
        if (gradeIdx !in prefixes.indices) return ""
        return prefixes[gradeIdx] + if (termIndex == 1) "上" else "下"
    }

    /** 从成绩学期字符串中提取起始学年与学期序号（如 "2024-2025 秋季" -> 2024 to 1） */
    fun parseSemesterLabelStartAndTerm(label: String): Pair<Int, Int>? {
        val ym = SEMESTER_PREFIX_YEAR_RE.find(label) ?: return null
        val startYear = ym.groupValues[1].toIntOrNull() ?: return null
        val term = ScheduleViewUtil.termSeqFromName(label)
        return if (term in 1..2) startYear to term else startYear to 0
    }

    /** 由日期 YYYY-MM-DD 自动推算所属学年学期标签（供自定义考试自动归属） */
    fun inferSemesterLabelFromDate(dateStr: String): String {
        val parts = dateStr.trim().split("-")
        if (parts.size != 3) return ""
        val y = parts[0].toIntOrNull() ?: return ""
        val m = parts[1].toIntOrNull() ?: return ""
        if (y !in 2000..2100 || m !in 1..12) return ""
        val (startYear, term) = currentAcademicTerm(y, m)
        val termLabel = if (term == 1) "秋季" else "春季"
        return "$startYear-${startYear + 1} $termLabel"
    }

    /** 基于学号前缀或已有成绩推荐入学年份（仅用于界面推荐高亮，需用户确认） */
    fun suggestEnrollmentYear(
        username: String,
        grades: List<GradeRecord>,
        nowYear: Int
    ): Int {
        val m = Regex("^(\\d{4})").find(username.trim())
        val fromUser = m?.groupValues?.get(1)?.toIntOrNull()
        if (fromUser != null && fromUser in 2005..minOf(2030, nowYear + 1)) {
            return fromUser
        }
        val earliest = earliestGradeStartYear(grades)
        if (earliest in 2005..2030) return earliest
        return 0
    }

    /** 从已有成绩里提取最早合法学年起始年（用于交叉校验提醒） */
    fun earliestGradeStartYear(grades: List<GradeRecord>): Int {
        var minYear = Int.MAX_VALUE
        for (g in grades) {
            val m = SEMESTER_PREFIX_YEAR_RE.find(g.semester) ?: continue
            val y = m.groupValues[1].toIntOrNull() ?: continue
            if (y in 2005..2030 && y < minYear) minYear = y
        }
        return if (minYear == Int.MAX_VALUE) 0 else minYear
    }

    /** 计算当前筛选成绩集的课程数、总学分、通过学分、本地加权估算均绩与补考/重修数 */
    fun computeGradeStats(grades: List<GradeRecord>): GradeStats {
        var totalCredits = 0.0
        var passedCredits = 0.0
        var gpaCredits = 0.0
        var gpaWeightedSum = 0.0
        var retakeCount = 0

        for (g in grades) {
            val cr = if (g.credits > 0.0) g.credits else g.creditsText.toDoubleOrNull() ?: 0.0
            totalCredits += cr
            val tier = classifyScoreTier(g.finalScore, g.gpa, g.examStatus)
            if (tier != ScoreTier.FAIL) {
                // 不明确为不及格且分数/绩点表明通过（或非 0 学分且已出成绩非挂科）
                val numFinal = g.finalScore.trim().toDoubleOrNull()
                val numGpa = g.gpa.trim().toDoubleOrNull()
                val isPassed = when {
                    numFinal != null -> numFinal >= 60.0
                    numGpa != null -> numGpa > 0.0
                    g.finalScore.trim() in PASS_TEXTS -> true
                    else -> false
                }
                if (isPassed) passedCredits += cr
            }
            val gpaVal = g.gpa.trim().toDoubleOrNull()
            if (cr > 0.0 && gpaVal != null && gpaVal >= 0.0) {
                gpaCredits += cr
                gpaWeightedSum += cr * gpaVal
            }
            val joinedStatus = "${g.examStatus} ${g.makeupWeightedScore} ${g.remark}"
            if (joinedStatus.contains("补考") || joinedStatus.contains("重修")) {
                retakeCount++
            }
        }
        val estGpa = if (gpaCredits > 0.0) gpaWeightedSum / gpaCredits else null
        return GradeStats(
            count = grades.size,
            totalCredits = totalCredits,
            passedCredits = passedCredits,
            estimatedGpa = estGpa,
            retakeCount = retakeCount
        )
    }

    private val PASS_TEXTS = setOf("优秀", "优", "良好", "良", "中等", "中", "及格", "合格", "通过")
    private val FAIL_TEXTS = setOf("不及格", "不合格", "未通过", "缺考", "旷考", "作弊", "取消资格")

    /** 判定单门成绩的语义着色档位 */
    fun classifyScoreTier(finalScore: String, gpa: String, examStatus: String): ScoreTier {
        val status = examStatus.trim()
        val score = finalScore.trim()
        if (score in FAIL_TEXTS || status.contains("缺考") || status.contains("不及格") || status.contains("违纪")) {
            return ScoreTier.FAIL
        }
        val num = score.toDoubleOrNull()
        if (num != null) {
            return when {
                num < 60.0 -> ScoreTier.FAIL
                num >= 85.0 -> ScoreTier.EXCELLENT
                else -> ScoreTier.PASS
            }
        }
        if (score in setOf("优秀", "优", "良好", "良")) return ScoreTier.EXCELLENT
        if (score in PASS_TEXTS) return ScoreTier.PASS
        val gpaNum = gpa.trim().toDoubleOrNull()
        if (gpaNum != null) {
            return when {
                gpaNum <= 0.0 -> ScoreTier.FAIL
                gpaNum >= 3.5 -> ScoreTier.EXCELLENT
                else -> ScoreTier.PASS
            }
        }
        return ScoreTier.NEUTRAL
    }

    // ===== 考试批次三层智能过滤 =====

    private val GENERAL_BATCH_EXACT = setOf(
        "期末考试", "期末", "补考", "补考考试", "缓考", "缓考考试",
        "期中考试", "期中", "重修", "重修考试", "结课考试", "正常考试",
        "毕业清考", "清考", "集中考试", "统一考试"
    )

    private val EXAM_SUFFIX_RE = Regex(
        "(期末考试|结课考试|期中考试|补考考试|重修考试|缓考考试|模拟考试|考试|期末|期中|补考|缓考|重修|结课)+$"
    )
    private val BRACKET_SEG_RE = Regex("[(\\[（【][^)\\]）】]{0,16}[)\\]）】]")
    private val LEVEL_TAIL_RE = Regex("(上册?|下册?|[甲乙丙丁ABCDabcde]+班?|Ⅰ|Ⅱ|Ⅲ|I{1,3}|[1234]+)$")
    private val CLEAN_CHAR_RE = Regex("[^\\u4E00-\\u9FA5A-Za-z0-9]")

    /**
     * 课程/批次名称归一化：
     * 1. 剥离分班后缀/括号后缀；
     * 2. 剥离「期末考试 / 结课考试 / 考试」等后缀；
     * 3. 剥离括号内容与末尾分册号；
     * 4. 去除空白标点并折叠连续重复汉字（兼容如 "概率论数数理统计期末考试" -> "概率论数理统计"）。
     */
    fun normalizeCourseToken(raw: String): String {
        var s = raw.trim()
        if (s.isEmpty()) return ""
        s = BRACKET_SEG_RE.replace(s, "")
        s = s.replace(Regex("\\s+"), "")
        // 剥离尾部考试类别后缀（可能多轮，如 "力学期末考试" -> 保留 "力学"，但去掉 "期末考试"）
        s = EXAM_SUFFIX_RE.replace(s, "")
        s = LEVEL_TAIL_RE.replace(s, "")
        s = CLEAN_CHAR_RE.replace(s, "").lowercase()
        // 折叠连续重复的中文字符（容错教务手误叠字，如 "数数" -> "数"）
        val sb = StringBuilder(s.length)
        var prev = '\u0000'
        for (ch in s) {
            if (ch == prev && ch.code in 0x4E00..0x9FA5) continue
            sb.append(ch)
            prev = ch
        }
        return sb.toString()
    }

    /** 去掉连接虚词后的核心字序列，提升 "概率论数理统计" 与 "概率论与数理统计" 的命中率 */
    private fun stripChineseConnectors(norm: String): String =
        norm.replace(Regex("[与和及的之]"), "")

    /** 有序字符覆盖率：shorter 是否几乎按序出现在 longer 中 */
    private fun orderedCharCoverage(shorter: String, longer: String): Double {
        if (shorter.isEmpty() || longer.isEmpty()) return 0.0
        var j = 0
        var matched = 0
        for (ch in shorter) {
            while (j < longer.length && longer[j] != ch) j++
            if (j < longer.length) {
                matched++
                j++
            }
        }
        return matched.toDouble() / shorter.length.toDouble()
    }

    private val TERM_PHRASE_RE = Regex("(\\d{4}\\s*[-－~—/]?\\s*\\d{0,4}\\s*|第\\s*[一二两三四1234]\\s*|秋|春|夏)学期")

    /**
     * 三层考试批次分类判定：
     * - 默认批次：已在入口/切学期请求中顺带返回 → SKIP_DEFAULT
     * - 第 1 层（全校通用）：含 "学年"、真实学期短语（避免把「力学期末」误切成「学期」）或去符号后属纯通用标签 → FETCH_GENERAL
     * - 第 2 层（单科公共课）：归一化后与学生当学期「上课列表」存在包含或 ≥85% 有序字覆盖 → FETCH_MATCHED
     * - 第 3 层（未命中）：自动跳过并在页底折叠栏支持人工点拉兜底 → SKIP_UNMATCHED
     */
    fun classifyExamBatch(
        batch: ExamBatchInfo,
        enrolledCourses: List<String>
    ): BatchDecision {
        if (batch.isDefault) return BatchDecision.SKIP_DEFAULT
        val rawName = batch.name.trim()
        if (rawName.isEmpty()) return BatchDecision.SKIP_UNMATCHED
        val compact = CLEAN_CHAR_RE.replace(rawName, "")
        if (rawName.contains("学年") || TERM_PHRASE_RE.containsMatchIn(rawName) || compact in GENERAL_BATCH_EXACT) {
            return BatchDecision.FETCH_GENERAL
        }
        val batchNorm = stripChineseConnectors(normalizeCourseToken(rawName))
        if (batchNorm.length < 2) return BatchDecision.SKIP_UNMATCHED

        for (course in enrolledCourses) {
            val courseNorm = stripChineseConnectors(normalizeCourseToken(course))
            if (courseNorm.length < 2) continue
            if (batchNorm == courseNorm) return BatchDecision.FETCH_MATCHED
            if (batchNorm.contains(courseNorm) || courseNorm.contains(batchNorm)) {
                return BatchDecision.FETCH_MATCHED
            }
            val shorter = if (batchNorm.length <= courseNorm.length) batchNorm else courseNorm
            val longer = if (batchNorm.length <= courseNorm.length) courseNorm else batchNorm
            if (shorter.length >= 4 && orderedCharCoverage(shorter, longer) >= 0.85) {
                return BatchDecision.FETCH_MATCHED
            }
        }
        return BatchDecision.SKIP_UNMATCHED
    }

    /** 解析原始考试日期时间串（如 "2026-12-20(09:00-11:00)"）为 Pair("YYYY-MM-DD", "HH:MM-HH:MM") */
    fun normalizeExamDateAndTime(rawDateTime: String): Pair<String, String> {
        val raw = rawDateTime.trim()
        if (raw.isEmpty()) return "" to ""
        var dateOut = ""
        val dm = DATE_IN_TEXT_RE.find(raw)
        if (dm != null) {
            val y = dm.groupValues[1].toIntOrNull()
            val m = dm.groupValues[2].toIntOrNull()
            val d = dm.groupValues[3].toIntOrNull()
            if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
                dateOut = "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
            }
        }
        var timeOut = ""
        val tm = TIME_RANGE_RE.find(raw)
        if (tm != null) {
            val t1 = padClock(tm.groupValues[1])
            val t2 = padClock(tm.groupValues[2])
            if (t1.isNotEmpty() && t2.isNotEmpty()) {
                timeOut = "$t1-$t2"
            }
        }
        return dateOut to timeOut
    }

    private fun padClock(raw: String): String {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return ""
        val h = parts[0].toIntOrNull() ?: return ""
        val m = parts[1].toIntOrNull() ?: return ""
        if (h !in 0..23 || m !in 0..59) return ""
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }
}
