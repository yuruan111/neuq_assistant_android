package com.yuruan.neuqassist.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 纯本地学业数据原子存储：
 * - 读写路径：{context.filesDir}/academic_local.json（已在 backup_rules / data_extraction_rules 中显式排除）
 * - 写入流程：Mutex 串行写队列 → 写 .tmp → fd.sync() → renameTo 原子替换
 * - 编解码采用零依赖纯 Kotlin JSON 实现（同时兼容真机与纯 JVM 单元测试，不依赖 Android org.json 桩）
 * - 日志脱敏：仅输出记录条数，绝不打印姓名、学号、成绩、考场座位或自由备注正文
 */
object AcademicLocalStore {

    private val mutex = Mutex()

    private fun targetFile(context: Context): File =
        File(context.applicationContext.filesDir, Keys.ACADEMIC_LOCAL_FILE)

    private fun tempFile(context: Context): File =
        File(context.applicationContext.filesDir, "${Keys.ACADEMIC_LOCAL_FILE}.tmp")

    suspend fun load(context: Context): AcademicLocalData = mutex.withLock {
        withContext(Dispatchers.IO) {
            loadUnlocked(context)
        }
    }

    suspend fun save(context: Context, data: AcademicLocalData) = mutex.withLock {
        withContext(Dispatchers.IO) {
            saveUnlocked(context, data)
        }
    }

    suspend fun update(
        context: Context,
        transform: (AcademicLocalData) -> AcademicLocalData
    ): AcademicLocalData = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = loadUnlocked(context)
            val next = transform(current)
            saveUnlocked(context, next)
            next
        }
    }

    /** 彻底物理删除本地学业数据文件及临时文件 */
    suspend fun clearAll(context: Context): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val mainOk = targetFile(context).let { !it.exists() || it.delete() }
            val tmpOk = tempFile(context).let { !it.exists() || it.delete() }
            Logger.info("已清除本地学业存储文件: ok=${mainOk && tmpOk}")
            mainOk && tmpOk
        }
    }

    private fun loadUnlocked(context: Context): AcademicLocalData {
        val file = targetFile(context)
        if (!file.exists()) return AcademicLocalData()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            fromJsonString(raw)
        } catch (e: Exception) {
            Logger.warn("读取本地学业存储失败: ${e.javaClass.simpleName}")
            AcademicLocalData()
        }
    }

    private fun saveUnlocked(context: Context, data: AcademicLocalData) {
        val target = targetFile(context)
        val tmp = tempFile(context)
        target.parentFile?.mkdirs()
        val jsonText = toJsonString(data)
        FileOutputStream(tmp).use { fos ->
            fos.write(jsonText.toByteArray(Charsets.UTF_8))
            fos.flush()
            try {
                fos.fd.sync()
            } catch (_: Exception) {
                // 个别文件系统不支持 sync 时忽略
            }
        }
        if (!tmp.renameTo(target)) {
            if (target.exists()) {
                target.delete()
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        Logger.info(
            "学业数据落盘成功: grades=${data.grades.size}, " +
                "otherGrades=${data.otherExamGrades.size}, " +
                "examTerms=${data.examTerms.size}, custom=${data.customExams.size}"
        )
    }

    // ===== 纯 Kotlin JSON 序列化与解析 =====

    internal fun toJsonString(data: AcademicLocalData): String {
        val map = linkedMapOf<String, Any?>(
            "schemaVersion" to data.schemaVersion,
            "accountTag" to data.accountTag,
            "gradesUpdatedAt" to data.gradesUpdatedAt,
            "otherExamsUpdatedAt" to data.otherExamsUpdatedAt,
            "semesterCalendarUpdatedAt" to data.semesterCalendarUpdatedAt,
            "officialGpa" to data.officialGpa,
            "campusGpa" to data.campusGpa,
            "grades" to data.grades.map { g ->
                linkedMapOf(
                    "semester" to g.semester,
                    "courseCode" to g.courseCode,
                    "courseNo" to g.courseNo,
                    "courseName" to g.courseName,
                    "courseCategory" to g.courseCategory,
                    "isElective" to g.isElective,
                    "credits" to g.credits,
                    "creditsText" to g.creditsText,
                    "regularScore" to g.regularScore,
                    "makeupWeightedScore" to g.makeupWeightedScore,
                    "finalScore" to g.finalScore,
                    "gpa" to g.gpa,
                    "examStatus" to g.examStatus,
                    "remark" to g.remark
                )
            },
            "otherExamGrades" to data.otherExamGrades.map { o ->
                linkedMapOf(
                    "subjectName" to o.subjectName,
                    "score" to o.score,
                    "passed" to o.passed,
                    "semester" to o.semester
                )
            },
            "otherExamSignUps" to data.otherExamSignUps.map { s ->
                linkedMapOf(
                    "subjectName" to s.subjectName,
                    "semester" to s.semester,
                    "status" to s.status,
                    "examDate" to s.examDate,
                    "remark" to s.remark
                )
            },
            "semesters" to data.semesters.map { sem ->
                linkedMapOf(
                    "id" to sem.id,
                    "schoolYear" to sem.schoolYear,
                    "termName" to sem.termName,
                    "displayName" to sem.displayName,
                    "startYear" to sem.startYear,
                    "termIndex" to sem.termIndex
                )
            },
            "examTerms" to data.examTerms.map { term ->
                linkedMapOf(
                    "semesterId" to term.semesterId,
                    "semesterName" to term.semesterName,
                    "sealed" to term.sealed,
                    "updatedAt" to term.updatedAt,
                    "enrolledCourses" to term.enrolledCourses,
                    "batches" to term.batches.map { b ->
                        linkedMapOf(
                            "id" to b.id,
                            "name" to b.name,
                            "fetched" to b.fetched,
                            "autoSkipped" to b.autoSkipped,
                            "isDefault" to b.isDefault
                        )
                    },
                    "exams" to term.exams.map { ex ->
                        linkedMapOf(
                            "semesterId" to ex.semesterId,
                            "semesterName" to ex.semesterName,
                            "batchId" to ex.batchId,
                            "batchName" to ex.batchName,
                            "courseNo" to ex.courseNo,
                            "courseName" to ex.courseName,
                            "examCategory" to ex.examCategory,
                            "examDate" to ex.examDate,
                            "examTime" to ex.examTime,
                            "rawDateTime" to ex.rawDateTime,
                            "room" to ex.room,
                            "seat" to ex.seat,
                            "status" to ex.status,
                            "otherNote" to ex.otherNote
                        )
                    }
                )
            },
            "customExams" to data.customExams.map { c ->
                linkedMapOf(
                    "id" to c.id,
                    "name" to c.name,
                    "category" to c.category,
                    "semesterLabel" to c.semesterLabel,
                    "examDate" to c.examDate,
                    "examTime" to c.examTime,
                    "room" to c.room,
                    "seat" to c.seat,
                    "note" to c.note,
                    "createdAt" to c.createdAt,
                    "updatedAt" to c.updatedAt
                )
            },
            "examNotes" to data.examNotes.map { n ->
                linkedMapOf(
                    "key" to n.key,
                    "note" to n.note,
                    "updatedAt" to n.updatedAt
                )
            }
        )
        return buildString { writeJsonValue(this, map) }
    }

    internal fun fromJsonString(raw: String): AcademicLocalData {
        if (raw.isBlank()) return AcademicLocalData()
        return try {
            val root = SimpleJsonReader(raw).parseObject() ?: return AcademicLocalData()
            val version = root.intVal("schemaVersion", 1)
            if (version <= 0) return AcademicLocalData()

            val grades = root.listOfObjects("grades").mapNotNull { o ->
                val name = o.strVal("courseName")
                if (name.isEmpty()) null else GradeRecord(
                    semester = o.strVal("semester"),
                    courseCode = o.strVal("courseCode"),
                    courseNo = o.strVal("courseNo"),
                    courseName = name,
                    courseCategory = o.strVal("courseCategory"),
                    isElective = o.strVal("isElective"),
                    credits = o.doubleVal("credits", 0.0),
                    creditsText = o.strVal("creditsText"),
                    regularScore = o.strVal("regularScore"),
                    makeupWeightedScore = o.strVal("makeupWeightedScore"),
                    finalScore = o.strVal("finalScore"),
                    gpa = o.strVal("gpa"),
                    examStatus = o.strVal("examStatus"),
                    remark = o.strVal("remark")
                )
            }

            val otherGrades = root.listOfObjects("otherExamGrades").mapNotNull { o ->
                val subj = o.strVal("subjectName")
                if (subj.isEmpty()) null else OtherExamGrade(
                    subjectName = subj,
                    score = o.strVal("score"),
                    passed = o.strVal("passed"),
                    semester = o.strVal("semester")
                )
            }

            val otherSignUps = root.listOfObjects("otherExamSignUps").mapNotNull { o ->
                val subj = o.strVal("subjectName")
                if (subj.isEmpty()) null else OtherExamSignUp(
                    subjectName = subj,
                    semester = o.strVal("semester"),
                    status = o.strVal("status"),
                    examDate = o.strVal("examDate"),
                    remark = o.strVal("remark")
                )
            }

            val semesters = root.listOfObjects("semesters").mapNotNull { o ->
                val id = o.strVal("id")
                if (id.isEmpty()) null else AcademicSemester(
                    id = id,
                    schoolYear = o.strVal("schoolYear"),
                    termName = o.strVal("termName"),
                    displayName = o.strVal("displayName"),
                    startYear = o.intVal("startYear", -1),
                    termIndex = o.intVal("termIndex", 0)
                )
            }

            val examTerms = root.listOfObjects("examTerms").mapNotNull { o ->
                val semId = o.strVal("semesterId")
                if (semId.isEmpty()) return@mapNotNull null
                val enrolled = o.listOfStrings("enrolledCourses")
                val batches = o.listOfObjects("batches").mapNotNull { bo ->
                    val bid = bo.strVal("id")
                    if (bid.isEmpty()) null else ExamBatchInfo(
                        id = bid,
                        name = bo.strVal("name"),
                        fetched = bo.boolVal("fetched", false),
                        autoSkipped = bo.boolVal("autoSkipped", false),
                        isDefault = bo.boolVal("isDefault", false)
                    )
                }
                val exams = o.listOfObjects("exams").mapNotNull { eo ->
                    val cname = eo.strVal("courseName")
                    if (cname.isEmpty()) null else EamsExamRecord(
                        semesterId = eo.strVal("semesterId", semId),
                        semesterName = eo.strVal("semesterName"),
                        batchId = eo.strVal("batchId"),
                        batchName = eo.strVal("batchName"),
                        courseNo = eo.strVal("courseNo"),
                        courseName = cname,
                        examCategory = eo.strVal("examCategory"),
                        examDate = eo.strVal("examDate"),
                        examTime = eo.strVal("examTime"),
                        rawDateTime = eo.strVal("rawDateTime"),
                        room = eo.strVal("room"),
                        seat = eo.strVal("seat"),
                        status = eo.strVal("status"),
                        otherNote = eo.strVal("otherNote")
                    )
                }
                SemesterExamCache(
                    semesterId = semId,
                    semesterName = o.strVal("semesterName"),
                    sealed = o.boolVal("sealed", false),
                    updatedAt = o.longVal("updatedAt", 0L),
                    enrolledCourses = enrolled,
                    batches = batches,
                    exams = exams
                )
            }

            val customExams = root.listOfObjects("customExams").mapNotNull { o ->
                val id = o.strVal("id")
                val name = o.strVal("name")
                if (id.isEmpty() || name.isEmpty()) null else CustomExamItem(
                    id = id,
                    name = name,
                    category = o.strVal("category", "自定义考试"),
                    semesterLabel = o.strVal("semesterLabel"),
                    examDate = o.strVal("examDate"),
                    examTime = o.strVal("examTime"),
                    room = o.strVal("room"),
                    seat = o.strVal("seat"),
                    note = o.strVal("note"),
                    createdAt = o.longVal("createdAt", 0L),
                    updatedAt = o.longVal("updatedAt", 0L)
                )
            }

            val examNotes = root.listOfObjects("examNotes").mapNotNull { o ->
                val key = o.strVal("key")
                if (key.isEmpty()) null else ExamNoteItem(
                    key = key,
                    note = o.strVal("note"),
                    updatedAt = o.longVal("updatedAt", 0L)
                )
            }

            AcademicLocalData(
                schemaVersion = version,
                accountTag = root.strVal("accountTag"),
                gradesUpdatedAt = root.longVal("gradesUpdatedAt", 0L),
                otherExamsUpdatedAt = root.longVal("otherExamsUpdatedAt", 0L),
                semesterCalendarUpdatedAt = root.longVal("semesterCalendarUpdatedAt", 0L),
                officialGpa = root.strVal("officialGpa"),
                campusGpa = root.strVal("campusGpa"),
                grades = grades,
                otherExamGrades = otherGrades,
                otherExamSignUps = otherSignUps,
                semesters = semesters,
                examTerms = examTerms,
                customExams = customExams,
                examNotes = examNotes
            )
        } catch (e: Exception) {
            Logger.warn("解析本地学业 JSON 失败，回退空态: ${e.javaClass.simpleName}")
            AcademicLocalData()
        }
    }

    private fun writeJsonValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean, is Int, is Long -> sb.append(value.toString())
            is Double -> sb.append(if (value.isNaN() || value.isInfinite()) "0" else value.toString())
            is String -> writeQuotedString(sb, value)
            is List<*> -> {
                sb.append('[')
                value.forEachIndexed { idx, elem ->
                    if (idx > 0) sb.append(',')
                    writeJsonValue(sb, elem)
                }
                sb.append(']')
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeQuotedString(sb, k.toString())
                    sb.append(':')
                    writeJsonValue(sb, v)
                }
                sb.append('}')
            }
            else -> writeQuotedString(sb, value.toString())
        }
    }

    private fun writeQuotedString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }
}

private fun Map<String, Any?>.strVal(key: String, default: String = ""): String =
    when (val v = this[key]) {
        null -> default
        is String -> v
        else -> v.toString()
    }

private fun Map<String, Any?>.intVal(key: String, default: Int): Int =
    when (val v = this[key]) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.longVal(key: String, default: Long): Long =
    when (val v = this[key]) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.doubleVal(key: String, default: Double): Double =
    when (val v = this[key]) {
        is Number -> v.toDouble().let { if (it.isNaN()) default else it }
        is String -> v.toDoubleOrNull() ?: default
        else -> default
    }

private fun Map<String, Any?>.boolVal(key: String, default: Boolean): Boolean =
    when (val v = this[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> default
    }

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.listOfObjects(key: String): List<Map<String, Any?>> =
    (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

private fun Map<String, Any?>.listOfStrings(key: String): List<String> =
    (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

/** 轻量级纯 Kotlin JSON 解析器（避免依赖 JVM 单测缺失的 Android org.json 实现） */
private class SimpleJsonReader(private val src: String) {
    private var pos = 0

    fun parseObject(): Map<String, Any?>? {
        skipWs()
        if (pos >= src.length || src[pos] != '{') return null
        val v = readObject()
        return v
    }

    private fun readValue(): Any? {
        skipWs()
        if (pos >= src.length) throw IllegalStateException("EOF")
        return when (val ch = src[pos]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't', 'f' -> readBoolean()
            'n' -> readNull()
            '-', in '0'..'9' -> readNumber()
            else -> throw IllegalStateException("Unexpected char $ch at $pos")
        }
    }

    private fun readObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWs()
            if (pos >= src.length || src[pos] != '"') throw IllegalStateException("Expected key quote at $pos")
            val key = readString()
            skipWs()
            if (pos >= src.length || src[pos] != ':') throw IllegalStateException("Expected ':' at $pos")
            pos++
            map[key] = readValue()
            skipWs()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            } else {
                throw IllegalStateException("Expected ',' or '}' at $pos")
            }
        }
        throw IllegalStateException("Unterminated object")
    }

    private fun readArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWs()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            list.add(readValue())
            skipWs()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            } else {
                throw IllegalStateException("Expected ',' or ']' at $pos")
            }
        }
        throw IllegalStateException("Unterminated array")
    }

    private fun readString(): String {
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            if (ch == '"') return sb.toString()
            if (ch == '\\') {
                if (pos >= src.length) throw IllegalStateException("Unterminated escape")
                when (val esc = src[pos++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (pos + 4 > src.length) throw IllegalStateException("Invalid unicode escape")
                        val hex = src.substring(pos, pos + 4)
                        pos += 4
                        sb.append(hex.toInt(16).toChar())
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        throw IllegalStateException("Unterminated string")
    }

    private fun readBoolean(): Boolean {
        return if (src.startsWith("true", pos)) {
            pos += 4
            true
        } else if (src.startsWith("false", pos)) {
            pos += 5
            false
        } else {
            throw IllegalStateException("Invalid boolean at $pos")
        }
    }

    private fun readNull(): Any? {
        if (src.startsWith("null", pos)) {
            pos += 4
            return null
        }
        throw IllegalStateException("Invalid null at $pos")
    }

    private fun readNumber(): Number {
        val start = pos
        while (pos < src.length && src[pos] in "0123456789+-.eE") pos++
        val token = src.substring(start, pos)
        return if (token.contains('.') || token.contains('e') || token.contains('E')) {
            token.toDouble()
        } else {
            token.toLong()
        }
    }

    private fun skipWs() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }
}
