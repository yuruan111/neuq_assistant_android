package com.yuruan.neuqassist.data

import org.json.JSONObject

/**
 * 树维教务（EAMS）学业相关 HTML / JSON 解析器。
 *
 * 覆盖：
 * - 限流/风控特征与会话失效判定
 * - 全部学年成绩与官方 GPA（historyCourseGrade.action）
 * - 校外资格考试成绩与报名记录（stdOtherExamSignUp.action）
 * - 考试安排入口页（tagId / 批次下拉 / 默认批次表 / 学期上课列表）
 * - 学期日历（dataQuery.action?dataType=semesterCalendar）
 * - 指定批次考试表（stdExamTable!examTable.action）
 */

data class HistoryGradesParseResult(
    val officialGpa: String,
    val campusGpa: String,
    val grades: List<GradeRecord>,
    val accountTag: String
)

data class OtherExamParseResult(
    val grades: List<OtherExamGrade>,
    val signUps: List<OtherExamSignUp>
)

data class ExamEntryParseResult(
    val tagId: String,
    val currentSemesterId: String,
    val currentSemesterName: String,
    val batches: List<ExamBatchInfo>,
    val defaultBatchId: String,
    val defaultExams: List<EamsExamRecord>,
    val enrolledCourses: List<String>,
    val accountTag: String
)

object AcademicParser {

    private val ROW_RE = Regex("<tr\\b[^>]*>([\\s\\S]*?)</tr>", RegexOption.IGNORE_CASE)
    private val TABLE_RE = Regex("<table\\b([^>]*)>([\\s\\S]*?)</table>", RegexOption.IGNORE_CASE)
    private val SELECT_RE = Regex("<select\\b([^>]*)>([\\s\\S]*?)</select>", RegexOption.IGNORE_CASE)
    private val OPTION_RE = Regex("<option\\b([^>]*)>([\\s\\S]*?)</option>", RegexOption.IGNORE_CASE)
    private val SEMESTER_TAG_RE = Regex("id\\s*=\\s*[\"'](semesterBar\\d+Semester)[\"']")
    private val SEMESTER_TAG_FALLBACK_RE = Regex("[\"'](semesterBar\\d+Semester)[\"']")
    private val SEMESTER_VAL_RE = Regex("semester\\.id[\"']?\\s*[:=,]\\s*[\"']?(\\d+)[\"']?")
    private val SELECTED_SEM_TEXT_RE = Regex("semesterBar\\d+Semester[^>]*>[\\s\\S]{0,400}?value\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)

    /** 判定响应是否触发教务系统 / WebVPN 网关限流或高频防护 */
    fun detectRateLimit(status: Int, body: String): Boolean {
        if (status == 429 || status == 403 || status == 483) return true
        if (body.isEmpty()) return false
        return body.contains("请不要过快点击") ||
            body.contains("访问过于频繁") ||
            body.contains("操作过于频繁") ||
            body.contains("点击过快") ||
            body.contains("请求过于频繁")
    }

    /** 判定响应是否表示未登录 / 登录会话已过期 */
    fun detectSessionExpired(status: Int, url: String, body: String): Boolean {
        if (status == 401 || status == 302) return true
        val lowerUrl = url.lowercase()
        if (lowerUrl.contains("/login") ||
            lowerUrl.contains("/authserver/") ||
            lowerUrl.contains("/do-login") ||
            lowerUrl.contains("/set-fingerprint") ||
            lowerUrl.contains("/fingerprint") ||
            lowerUrl.contains("cas_login")
        ) {
            return true
        }
        return body.contains("请登录") ||
            body.contains("会话已经被过期") ||
            body.contains("会话已过期") ||
            body.contains("casLoginForm") ||
            body.contains("pwdDefaultEncryptSalt") ||
            body.contains("form['password']") ||
            body.contains("/do-login") ||
            body.contains("/set-fingerprint")
    }

    /** 解码常见 HTML 实体与空白 */
    private fun cleanHtmlText(html: String): String {
        val noTags = html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]*>"), " ")
        return noTags
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractCells(rowHtml: String, tag: String): List<String> {
        val re = Regex("<$tag\\b[^>]*>([\\s\\S]*?)</$tag>", RegexOption.IGNORE_CASE)
        return re.findAll(rowHtml).map { cleanHtmlText(it.groupValues[1]) }.toList()
    }

    private fun extractAttr(attrs: String, name: String): String {
        val re = Regex("\\b$name\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))", RegexOption.IGNORE_CASE)
        val m = re.find(attrs) ?: return ""
        return (m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } }).trim()
    }

    private fun normalizeHeader(raw: String): String =
        raw.replace(Regex("[\\s()（）:：]"), "")

    /** 从 HTML 中提取脱敏账号指纹（优先学号，绝不保留原始字符串） */
    fun extractAccountTagFromHtml(html: String): String {
        val patterns = listOf(
            Regex("std\\.code[\"']?\\s*[:=,]\\s*[\"'](\\d{6,14})[\"']"),
            Regex("学号[：:\\s]*(\\d{6,14})"),
            Regex("bg\\.form\\.addInput\\(\\s*form\\s*,\\s*[\"']ids[\"']\\s*,\\s*[\"'](\\d{4,14})[\"']"),
            Regex("class\\s*=\\s*[\"'][^\"']*personal-name[^\"']*[\"'][^>]*>([^<]+)<"),
            Regex("class\\s*=\\s*[\"'][^\"']*user[^\"']*[\"'][^>]*>[^<]*\\((\\d{6,14})\\)")
        )
        for (p in patterns) {
            val m = p.find(html) ?: continue
            val raw = m.groupValues[1].trim()
            if (raw.isNotEmpty()) return AcademicCalculator.hashAccountTag(raw)
        }
        return ""
    }

    // ===== 1. 各学年成绩解析 =====

    fun parseHistoryGradesHtml(html: String): HistoryGradesParseResult {
        var officialGpa = ""
        var campusGpa = ""

        // 从文本或汇总行提取两个官方绩点
        val plain = cleanHtmlText(
            html.replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        )
        Regex("总平均绩点[：:\\s]*([0-9]+(?:\\.[0-9]+)?)").find(plain)?.let {
            officialGpa = it.groupValues[1].trim()
        }
        Regex("校内专用绩点[：:\\s]*([0-9]+(?:\\.[0-9]+)?)").find(plain)?.let {
            campusGpa = it.groupValues[1].trim()
        }

        val tables = TABLE_RE.findAll(html).toList()
        var detailRows: Pair<List<String>, List<List<String>>>? = null

        for (tm in tables) {
            val tableHtml = tm.groupValues[2]
            val parsed = parseTableRows(tableHtml)
            val headersNorm = parsed.first.map { normalizeHeader(it) }
            // 若是摘要汇总表，也尝试从其中提取双绩点
            if (headersNorm.any { it.contains("总平均绩点") || it.contains("校内专用绩点") }) {
                for (row in parsed.second) {
                    for (i in 0 until minOf(headersNorm.size, row.size)) {
                        val h = headersNorm[i]
                        val v = row[i].trim()
                        if (h.contains("总平均绩点") && v.isNotEmpty() && officialGpa.isEmpty()) {
                            officialGpa = v
                        } else if (h.contains("校内专用绩点") && v.isNotEmpty() && campusGpa.isEmpty()) {
                            campusGpa = v
                        }
                    }
                }
            }
            if (headersNorm.any { it.contains("课程名称") } &&
                headersNorm.any { it.contains("学年") || it.contains("最终") || it.contains("绩点") || it.contains("学分") }
            ) {
                detailRows = parsed
                break
            }
        }

        val grades = mutableListOf<GradeRecord>()
        if (detailRows != null) {
            val headers = detailRows.first.map { normalizeHeader(it) }
            for (row in detailRows.second) {
                val map = mapRowByHeaders(headers, row)
                val courseName = firstNonEmpty(map, "课程名称", "课程")
                if (courseName.isEmpty() || isPlaceholderRow(courseName)) continue
                val creditsText = firstNonEmpty(map, "学分")
                grades.add(
                    GradeRecord(
                        semester = firstNonEmpty(map, "学年学期", "学期"),
                        courseCode = firstNonEmpty(map, "课程代码"),
                        courseNo = firstNonEmpty(map, "课程序号"),
                        courseName = courseName,
                        courseCategory = firstNonEmpty(map, "课程类别", "课程性质"),
                        isElective = firstNonEmpty(map, "是否选修", "选修"),
                        credits = creditsText.toDoubleOrNull() ?: 0.0,
                        creditsText = creditsText,
                        regularScore = firstNonEmpty(map, "总评成绩", "平时成绩", "总评"),
                        makeupWeightedScore = firstNonEmpty(map, "补考加权总成绩", "补考总评", "补考成绩"),
                        finalScore = firstNonEmpty(map, "最终", "最终成绩", "成绩"),
                        gpa = firstNonEmpty(map, "绩点"),
                        examStatus = firstNonEmpty(map, "考试情况", "修读方式"),
                        remark = firstNonEmpty(map, "备注")
                    )
                )
            }
        }

        return HistoryGradesParseResult(
            officialGpa = officialGpa,
            campusGpa = campusGpa,
            grades = grades,
            accountTag = extractAccountTagFromHtml(html)
        )
    }

    // ===== 2. 校外（资格）考试解析 =====

    fun parseOtherExamHtml(html: String): OtherExamParseResult {
        val grades = mutableListOf<OtherExamGrade>()
        val signUps = mutableListOf<OtherExamSignUp>()

        for (tm in TABLE_RE.findAll(html)) {
            val startIdx = tm.range.first
            val contextBefore = cleanHtmlText(html.substring(maxOf(0, startIdx - 300), startIdx))
            val (rawHeaders, rows) = parseTableRows(tm.groupValues[2])
            if (rawHeaders.isEmpty()) continue
            val headers = rawHeaders.map { normalizeHeader(it) }

            val looksLikeGrade = contextBefore.contains("成绩") ||
                headers.any { it == "成绩" || it.contains("是否通过") || it == "通过" }
            val looksLikeSignUp = contextBefore.contains("报名") ||
                headers.any { it.contains("报名状态") || it == "状态" || it.contains("准考证") }

            if (looksLikeGrade && !looksLikeSignUp) {
                for (row in rows) {
                    val map = mapRowByHeaders(headers, row)
                    val subject = firstNonEmpty(map, "科目名称", "考试科目", "科目", "考试名称", "名称")
                    if (subject.isEmpty() || isPlaceholderRow(subject)) continue
                    grades.add(
                        OtherExamGrade(
                            subjectName = subject,
                            score = firstNonEmpty(map, "成绩", "分数", "等级"),
                            passed = firstNonEmpty(map, "是否通过", "通过", "结果"),
                            semester = firstNonEmpty(map, "学年度学期", "学年学期", "学期")
                        )
                    )
                }
            } else if (looksLikeSignUp || headers.any { it.contains("科目") || it.contains("考试") }) {
                for (row in rows) {
                    val map = mapRowByHeaders(headers, row)
                    val subject = firstNonEmpty(map, "科目名称", "考试科目", "科目", "考试名称", "名称")
                    if (subject.isEmpty() || isPlaceholderRow(subject)) continue
                    if (looksLikeGrade && grades.isEmpty() && firstNonEmpty(map, "成绩").isNotEmpty()) {
                        grades.add(
                            OtherExamGrade(
                                subjectName = subject,
                                score = firstNonEmpty(map, "成绩", "分数", "等级"),
                                passed = firstNonEmpty(map, "是否通过", "通过", "结果"),
                                semester = firstNonEmpty(map, "学年度学期", "学年学期", "学期")
                            )
                        )
                    } else {
                        signUps.add(
                            OtherExamSignUp(
                                subjectName = subject,
                                semester = firstNonEmpty(map, "学年度学期", "学年学期", "学期"),
                                status = firstNonEmpty(map, "报名状态", "状态", "审核状态"),
                                examDate = firstNonEmpty(map, "考试时间", "考试日期"),
                                remark = firstNonEmpty(map, "备注", "说明")
                            )
                        )
                    }
                }
            }
        }

        return OtherExamParseResult(grades = grades, signUps = signUps)
    }

    // ===== 3. 考试安排入口页 & 批次解析 =====

    fun parseExamEntryHtml(html: String): ExamEntryParseResult {
        val tagId = SEMESTER_TAG_RE.find(html)?.groupValues?.get(1)
            ?: SEMESTER_TAG_FALLBACK_RE.find(html)?.groupValues?.get(1)
            ?: ""

        var currentSemId = SEMESTER_VAL_RE.find(html)?.groupValues?.get(1) ?: ""
        if (currentSemId.isEmpty()) {
            currentSemId = SELECTED_SEM_TEXT_RE.find(html)?.groupValues?.get(1) ?: ""
        }
        val currentSemName = Regex("class\\s*=\\s*[\"'][^\"']*calendar-text[^\"']*[\"'][^>]*>([^<]+)<")
            .find(html)?.groupValues?.get(1)?.let { cleanHtmlText(it) } ?: ""

        // 解析 #examBatchId 下拉选项
        val batches = mutableListOf<ExamBatchInfo>()
        var defaultBatchId = ""
        var defaultBatchName = ""
        for (sm in SELECT_RE.findAll(html)) {
            val attrs = sm.groupValues[1]
            val idAttr = extractAttr(attrs, "id")
            val nameAttr = extractAttr(attrs, "name")
            if (idAttr.equals("examBatchId", ignoreCase = true) ||
                nameAttr.equals("examBatch.id", ignoreCase = true) ||
                attrs.contains("examBatch", ignoreCase = true)
            ) {
                for (om in OPTION_RE.findAll(sm.groupValues[2])) {
                    val optAttrs = om.groupValues[1]
                    val value = extractAttr(optAttrs, "value")
                    val text = cleanHtmlText(om.groupValues[2])
                    if (value.isEmpty() || text.contains("请选择")) continue
                    val isSel = Regex("\\bselected\\b", RegexOption.IGNORE_CASE).containsMatchIn(optAttrs)
                    if (isSel && defaultBatchId.isEmpty()) {
                        defaultBatchId = value
                        defaultBatchName = text
                    }
                    batches.add(
                        ExamBatchInfo(
                            id = value,
                            name = text,
                            fetched = isSel,
                            autoSkipped = false,
                            isDefault = isSel
                        )
                    )
                }
                break
            }
        }
        if (defaultBatchId.isEmpty() && batches.isNotEmpty()) {
            val first = batches[0].copy(fetched = true, isDefault = true)
            batches[0] = first
            defaultBatchId = first.id
            defaultBatchName = first.name
        }

        // 解析默认批次考试表 & 学期上课列表
        val enrolledCourses = linkedSetOf<String>()
        val defaultExams = mutableListOf<EamsExamRecord>()

        for (tm in TABLE_RE.findAll(html)) {
            val tableHtml = tm.groupValues[2]
            val (rawHeaders, rows) = parseTableRows(tableHtml)
            if (rawHeaders.isEmpty()) continue
            val headers = rawHeaders.map { normalizeHeader(it) }

            val isExamTable = headers.any { it.contains("考试时间") || it.contains("考试日期") || it.contains("考试地点") || it.contains("座位") }
            val isCourseListTable = !isExamTable &&
                headers.any { it.contains("课程名称") || it == "课程" } &&
                headers.any { it.contains("课程序号") || it.contains("课程代码") || it.contains("教师") || it.contains("学分") || it.contains("班级") }

            if (isExamTable && defaultExams.isEmpty()) {
                defaultExams.addAll(
                    extractExamRows(
                        headers = headers,
                        rows = rows,
                        semesterId = currentSemId,
                        semesterName = currentSemName,
                        batchId = defaultBatchId,
                        batchName = defaultBatchName
                    )
                )
            } else if (isCourseListTable) {
                for (row in rows) {
                    val map = mapRowByHeaders(headers, row)
                    val cname = firstNonEmpty(map, "课程名称", "课程")
                    if (cname.isNotEmpty() && !isPlaceholderRow(cname)) {
                        enrolledCourses.add(cname)
                    }
                }
            }
        }

        // 如果页面以 ul/li 或 span 呈现上课列表但上面表格未匹配到，兜底扫描「学期上课列表」后区块
        if (enrolledCourses.isEmpty()) {
            val idx = html.indexOf("上课列表")
            if (idx >= 0) {
                val seg = html.substring(idx, minOf(html.length, idx + 8000))
                for (tm in TABLE_RE.findAll(seg)) {
                    val (rawHeaders, rows) = parseTableRows(tm.groupValues[2])
                    val headers = rawHeaders.map { normalizeHeader(it) }
                    for (row in rows) {
                        val map = mapRowByHeaders(headers, row)
                        val cname = firstNonEmpty(map, "课程名称", "课程")
                        if (cname.isNotEmpty() && !isPlaceholderRow(cname)) {
                            enrolledCourses.add(cname)
                        }
                    }
                    if (enrolledCourses.isNotEmpty()) break
                }
            }
        }

        return ExamEntryParseResult(
            tagId = tagId,
            currentSemesterId = currentSemId,
            currentSemesterName = currentSemName,
            batches = batches,
            defaultBatchId = defaultBatchId,
            defaultExams = defaultExams,
            enrolledCourses = enrolledCourses.toList(),
            accountTag = extractAccountTagFromHtml(html)
        )
    }

    /** 解析指定批次考试安排 HTML */
    fun parseExamBatchTableHtml(
        html: String,
        semesterId: String,
        semesterName: String,
        batchId: String,
        batchName: String
    ): List<EamsExamRecord> {
        for (tm in TABLE_RE.findAll(html)) {
            val (rawHeaders, rows) = parseTableRows(tm.groupValues[2])
            if (rawHeaders.isEmpty()) continue
            val headers = rawHeaders.map { normalizeHeader(it) }
            if (headers.any { it.contains("课程名称") || it == "课程" } &&
                headers.any { it.contains("考试") || it.contains("时间") || it.contains("地点") || it.contains("座位") }
            ) {
                return extractExamRows(headers, rows, semesterId, semesterName, batchId, batchName)
            }
        }
        return emptyList()
    }

    private fun extractExamRows(
        headers: List<String>,
        rows: List<List<String>>,
        semesterId: String,
        semesterName: String,
        batchId: String,
        batchName: String
    ): List<EamsExamRecord> {
        val out = mutableListOf<EamsExamRecord>()
        for (row in rows) {
            val map = mapRowByHeaders(headers, row)
            val courseName = firstNonEmpty(map, "课程名称", "课程")
            if (courseName.isEmpty() || isPlaceholderRow(courseName)) continue

            val rawDt = buildString {
                val combined = firstNonEmpty(map, "考试日期和时间", "考试日期时间", "考试时间", "时间安排")
                if (combined.isNotEmpty()) {
                    append(combined)
                } else {
                    val d = firstNonEmpty(map, "考试日期", "日期")
                    val t = firstNonEmpty(map, "具体时间", "起止时间")
                    append(listOf(d, t).filter { it.isNotEmpty() }.joinToString(" "))
                }
            }.trim()
            val (normDate, normTime) = AcademicCalculator.normalizeExamDateAndTime(rawDt)

            val cat = firstNonEmpty(map, "考试类型", "考试类别", "批次").ifEmpty { batchName }
            out.add(
                EamsExamRecord(
                    semesterId = semesterId,
                    semesterName = semesterName,
                    batchId = batchId,
                    batchName = batchName,
                    courseNo = firstNonEmpty(map, "课程序号", "课程代码"),
                    courseName = courseName,
                    examCategory = cat,
                    examDate = normDate,
                    examTime = normTime,
                    rawDateTime = rawDt,
                    room = firstNonEmpty(map, "考试地点", "考场", "教室"),
                    seat = firstNonEmpty(map, "座位号", "座位"),
                    status = firstNonEmpty(map, "考试情况", "考试状态", "状态"),
                    otherNote = firstNonEmpty(map, "其它说明", "其他说明", "备注", "说明")
                )
            )
        }
        return out
    }

    /** 解析 dataQuery.action 返回的 semesterCalendar（兼容 JSON 与宽松 JS 对象） */
    fun parseSemesterCalendarJson(raw: String): List<AcademicSemester> {
        val list = mutableListOf<AcademicSemester>()
        try {
            val root = JSONObject(raw)
            val semestersObj = root.optJSONObject("semesters")
            if (semestersObj != null) {
                for (gk in semestersObj.keys()) {
                    val arr = semestersObj.optJSONArray(gk) ?: continue
                    for (i in 0 until arr.length()) {
                        val rec = arr.optJSONObject(i) ?: continue
                        val id = rec.optString("id", "").trim()
                        val schoolYear = rec.optString("schoolYear", "").trim()
                        val name = rec.optString("name", "").trim()
                        if (id.isEmpty()) continue
                        val startYear = AcademicCalculator.parseSchoolYearStart(schoolYear)
                        val termIndex = ScheduleViewUtil.termSeqFromName(name)
                        val disp = listOf(schoolYear, if (name.endsWith("学期")) name else "${name}学期")
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                        list.add(
                            AcademicSemester(
                                id = id,
                                schoolYear = schoolYear,
                                termName = name,
                                displayName = disp,
                                startYear = startYear,
                                termIndex = termIndex
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) return list
            }
        } catch (_: Exception) {
            // 回退正则解析
        }

        val re = Regex(
            "\"?id\"?\\s*:\\s*\"?(\\d+)\"?[^{}]*?\"?schoolYear\"?\\s*:\\s*[\"']([^\"']*)[\"']" +
                "[^{}]*?\"?name\"?\\s*:\\s*[\"']([^\"']*)[\"']"
        )
        for (m in re.findAll(raw)) {
            val id = m.groupValues[1].trim()
            val schoolYear = m.groupValues[2].trim()
            val name = m.groupValues[3].trim()
            val startYear = AcademicCalculator.parseSchoolYearStart(schoolYear)
            val termIndex = ScheduleViewUtil.termSeqFromName(name)
            val disp = listOf(schoolYear, if (name.endsWith("学期")) name else "${name}学期")
                .filter { it.isNotBlank() }
                .joinToString(" ")
            list.add(
                AcademicSemester(
                    id = id,
                    schoolYear = schoolYear,
                    termName = name,
                    displayName = disp,
                    startYear = startYear,
                    termIndex = termIndex
                )
            )
        }
        return list
    }

    // ===== 表格通用工具 =====

    private fun parseTableRows(tableHtml: String): Pair<List<String>, List<List<String>>> {
        var headers: List<String> = emptyList()
        val dataRows = mutableListOf<List<String>>()
        for (rm in ROW_RE.findAll(tableHtml)) {
            val rowHtml = rm.groupValues[1]
            val thCells = extractCells(rowHtml, "th")
            if (thCells.isNotEmpty()) {
                if (headers.isEmpty()) headers = thCells
                continue
            }
            val tdCells = extractCells(rowHtml, "td")
            if (tdCells.isEmpty()) continue
            if (headers.isEmpty() && tdCells.any {
                    val n = normalizeHeader(it)
                    n.contains("课程名称") || n.contains("科目名称") || n == "考试科目" || n == "课程"
                }
            ) {
                headers = tdCells
                continue
            }
            dataRows.add(tdCells)
        }
        return headers to dataRows
    }

    private fun mapRowByHeaders(headers: List<String>, row: List<String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val limit = minOf(headers.size, row.size)
        for (i in 0 until limit) {
            val h = headers[i]
            if (h.isNotEmpty() && !out.containsKey(h)) {
                out[h] = row[i].trim()
            }
        }
        return out
    }

    private fun firstNonEmpty(map: Map<String, String>, vararg keys: String): String {
        for (k in keys) {
            val exact = map[k]
            if (!exact.isNullOrEmpty()) return exact
        }
        for (k in keys) {
            for ((hk, hv) in map) {
                if (hk.contains(k) && hv.isNotEmpty()) return hv
            }
        }
        return ""
    }

    private fun isPlaceholderRow(text: String): Boolean {
        val t = text.trim()
        return t.contains("没有") ||
            t.contains("暂无") ||
            t.contains("无数据") ||
            t.contains("未查询到") ||
            t == "合计" ||
            t == "总计"
    }
}
