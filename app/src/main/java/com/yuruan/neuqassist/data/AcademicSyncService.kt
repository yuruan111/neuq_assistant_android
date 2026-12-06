package com.yuruan.neuqassist.data

import android.content.Context
import com.yuruan.neuqassist.net.WebvpnCrypto
import com.yuruan.neuqassist.ui.WebFetchHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URLEncoder
import kotlin.random.Random

/**
 * 学业同步结果状态机：
 * - Success：正常完成（全部已增量落盘）
 * - Cooldown / RateLimited：命中限流熔断（60 秒倒计时，绝不自动重试）
 * - SessionExpired：会话失效或未登录（保留已落盘进度，引导前往 WebLogin）
 * - AccountMismatch：检测到不同教务账号指纹，防止本地数据串号
 * - PausedForSegment：WebVPN 批量补齐历史考试每 12 次请求自动暂停分段
 * - Cancelled：用户取消或页面切后台优雅暂停（已完成模块/学期已落盘）
 */
sealed class AcademicSyncOutcome {
    data class Success(val data: AcademicLocalData, val summary: String) : AcademicSyncOutcome()
    data class Cooldown(val remainSeconds: Int) : AcademicSyncOutcome()
    data class RateLimited(val cooldownSeconds: Int = 60) : AcademicSyncOutcome()
    data class SessionExpired(val message: String, val partialData: AcademicLocalData) : AcademicSyncOutcome()
    data class AccountMismatch(val newAccountTag: String, val partialData: AcademicLocalData) : AcademicSyncOutcome()
    data class PausedForSegment(
        val data: AcademicLocalData,
        val requestsDone: Int,
        val remainingSemesters: Int,
        val nextSemesterName: String
    ) : AcademicSyncOutcome()
    data class Cancelled(val data: AcademicLocalData, val message: String) : AcademicSyncOutcome()
    data class Failed(val message: String, val partialData: AcademicLocalData) : AcademicSyncOutcome()
}

/**
 * 学业网络同步服务（防网关屏蔽与四重减负实现）：
 * - 全局 Mutex 单飞队列，严禁并发请求教务；
 * - 分通道自适应随机抖动节流（直连 3.5~5.0s / WebVPN 5.0~6.5s）；
 * - 隐藏 WebView 复用 10 分钟预热上下文，走 assets/academic_inject.js 同源 XHR；
 * - 命中 429/403/483 或频繁提示立即中止并写入 60s 持久冷却；
 * - 每完成一个模块或学期即增量原子落盘，绝不覆盖用户自定义考试与自由备注。
 */
class AcademicSyncService(
    private val context: Context,
    private val settings: SettingsStore
) {

    private val syncMutex = Mutex()

    @Volatile
    private var lastEamsRequestAt: Long = 0L

    @Volatile
    private var warmBase: String = ""

    @Volatile
    private var warmAt: Long = 0L

    @Volatile
    var cancelRequested: Boolean = false
        private set

    fun invalidateWarm() {
        warmBase = ""
        warmAt = 0L
    }

    fun requestCancel() {
        cancelRequested = true
    }

    /** 获取当前生效的冷却剩余秒数（0 表示无冷却） */
    fun cooldownRemainSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val until = settings.academicCooldownUntil
        if (until <= nowMs) {
            if (until > 0L) settings.academicCooldownUntil = 0L
            return 0
        }
        return (((until - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
    }

    private fun eamsBaseUrl(useWebvpn: Boolean): String = if (useWebvpn) {
        WebvpnCrypto.buildResourceUrl(AppConfig.DEFAULT_WEBVPN_BASE_URL, AppConfig.DEFAULT_BASE_URL)
    } else {
        AppConfig.DEFAULT_BASE_URL
    }

    private suspend fun ensureSessionAndWarm(
        useWebvpn: Boolean,
        sessionCookies: String,
        onProgress: (String) -> Unit
    ): Pair<Boolean, String> {
        val base = eamsBaseUrl(useWebvpn)
        if (sessionCookies.isNotEmpty()) {
            val urls = if (useWebvpn) {
                listOf("${AppConfig.DEFAULT_WEBVPN_BASE_URL}/")
            } else {
                listOf("http://jwxt.neuq.edu.cn/eams/", "http://jwxt.neuq.edu.cn/")
            }
            WebFetchHelper.seedCookies(sessionCookies, urls)
        }
        val now = System.currentTimeMillis()
        val lastUrl = WebFetchHelper.lastLoadedUrl ?: ""
        val warmValid = warmBase == base &&
            (now - warmAt) < AcademicCalculator.EAMS_WARM_TTL_MS &&
            lastUrl.startsWith(base)
        if (warmValid) {
            return true to lastUrl
        }
        checkCancelled()
        waitThrottle(useWebvpn, onProgress)
        onProgress("正在预热教务上下文…")
        val (loaded, landedUrl) = WebFetchHelper.warmupPage(context, "${base}homeExt.action")
        lastEamsRequestAt = System.currentTimeMillis()
        if (!loaded) {
            return false to landedUrl
        }
        val html = WebFetchHelper.runJs("document.documentElement ? document.documentElement.outerHTML : ''")
        if (AcademicParser.detectRateLimit(200, html)) {
            throw RateLimitTriggeredException()
        }
        if (AcademicParser.detectSessionExpired(200, landedUrl, html) ||
            !landedUrl.lowercase().contains("/eams/")
        ) {
            throw SessionExpiredException("登录会话已失效，请前往网页登录刷新会话")
        }
        warmBase = base
        warmAt = System.currentTimeMillis()
        return true to landedUrl
    }

    private class RateLimitTriggeredException : Exception("触发限流")
    private class SessionExpiredException(msg: String) : Exception(msg)
    private class AccountMismatchException(val newTag: String) : Exception("账号不一致")

    private fun checkCancelled() {
        if (cancelRequested) {
            throw CancellationException("同步已暂停")
        }
    }

    private suspend fun waitThrottle(
        useWebvpn: Boolean,
        onProgress: (String) -> Unit
    ) {
        val remainCd = cooldownRemainSeconds()
        if (remainCd > 0) {
            throw RateLimitTriggeredException()
        }
        val prev = lastEamsRequestAt
        if (prev <= 0L) return
        val minMs = if (useWebvpn) AcademicCalculator.WEBVPN_MIN_DELAY_MS else AcademicCalculator.EAMS_MIN_DELAY_MS
        val maxMs = if (useWebvpn) AcademicCalculator.WEBVPN_MAX_DELAY_MS else AcademicCalculator.EAMS_MAX_DELAY_MS
        val target = Random.nextLong(minMs, maxMs + 1L)
        val elapsed = System.currentTimeMillis() - prev
        val waitMs = target - elapsed
        if (waitMs > 0L) {
            val sec = ((waitMs + 499L) / 1000L).coerceAtLeast(1L)
            onProgress("节流保护等待 ${sec}s…")
            delay(waitMs)
        }
        checkCancelled()
    }

    private suspend fun performXhr(
        useWebvpn: Boolean,
        sessionCookies: String,
        method: String,
        relativePath: String,
        formBody: String = "",
        onProgress: (String) -> Unit
    ): WebFetchHelper.AcademicXhrResponse {
        checkCancelled()
        val (warmOk, landed) = ensureSessionAndWarm(useWebvpn, sessionCookies, onProgress)
        if (!warmOk) {
            invalidateWarm()
            throw AppError.fetch("教务页面加载失败，请检查网络或重新网页登录")
        }
        waitThrottle(useWebvpn, onProgress)
        val resp = WebFetchHelper.academicXhr(context, method, relativePath, formBody)
        lastEamsRequestAt = System.currentTimeMillis()
        if (AcademicParser.detectRateLimit(resp.status, resp.body)) {
            throw RateLimitTriggeredException()
        }
        if (AcademicParser.detectSessionExpired(resp.status, resp.url.ifEmpty { landed }, resp.body)) {
            invalidateWarm()
            throw SessionExpiredException("教务会话已过期，请前往网页登录刷新会话")
        }
        if (resp.status == 0 || resp.status >= 400 || resp.body.isEmpty()) {
            throw AppError.fetch(
                "教务请求异常（状态码 ${resp.status}${if (resp.error.isNotEmpty()) "：${resp.error}" else ""}）"
            )
        }
        return resp
    }

    /** 校验账号指纹（防止换号导致成绩/考试数据混杂）；返回确定写入的 accountTag */
    private fun verifyOrAdoptAccountTag(
        existingTag: String,
        newTag: String,
        allowAccountSwitch: Boolean
    ): String {
        if (newTag.isEmpty()) return existingTag
        if (existingTag.isNotEmpty() && existingTag != newTag && !allowAccountSwitch) {
            throw AccountMismatchException(newTag)
        }
        return newTag
    }

    private suspend fun fetchAndSaveGrades(
        useWebvpn: Boolean,
        sessionCookies: String,
        allowAccountSwitch: Boolean,
        onProgress: (String) -> Unit
    ): AcademicLocalData {
        onProgress("正在获取全部学年成绩（1/3）…")
        val resp = performXhr(
            useWebvpn = useWebvpn,
            sessionCookies = sessionCookies,
            method = "GET",
            relativePath = "teach/grade/course/person!historyCourseGrade.action?projectType=MAJOR",
            onProgress = onProgress
        )
        val parsed = AcademicParser.parseHistoryGradesHtml(resp.body)
        var mismatchTag = ""
        val saved = AcademicLocalStore.update(context) { cur ->
            val resolvedTag = try {
                verifyOrAdoptAccountTag(cur.accountTag, parsed.accountTag, allowAccountSwitch)
            } catch (e: AccountMismatchException) {
                mismatchTag = e.newTag
                return@update cur
            }
            val resetSnapshots = allowAccountSwitch && cur.accountTag.isNotEmpty() &&
                resolvedTag.isNotEmpty() && cur.accountTag != resolvedTag
            cur.copy(
                accountTag = resolvedTag,
                gradesUpdatedAt = System.currentTimeMillis(),
                officialGpa = parsed.officialGpa,
                campusGpa = parsed.campusGpa,
                grades = parsed.grades,
                otherExamGrades = if (resetSnapshots) emptyList() else cur.otherExamGrades,
                otherExamSignUps = if (resetSnapshots) emptyList() else cur.otherExamSignUps,
                examTerms = if (resetSnapshots) emptyList() else cur.examTerms,
                semesters = if (resetSnapshots) emptyList() else cur.semesters
            )
        }
        if (mismatchTag.isNotEmpty()) throw AccountMismatchException(mismatchTag)
        return saved
    }

    private suspend fun fetchAndSaveOtherExams(
        useWebvpn: Boolean,
        sessionCookies: String,
        onProgress: (String) -> Unit
    ): AcademicLocalData {
        onProgress("正在获取校外考试成绩与报名记录（2/3）…")
        val resp = performXhr(
            useWebvpn = useWebvpn,
            sessionCookies = sessionCookies,
            method = "GET",
            relativePath = "stdOtherExamSignUp.action",
            onProgress = onProgress
        )
        val parsed = AcademicParser.parseOtherExamHtml(resp.body)
        return AcademicLocalStore.update(context) { cur ->
            cur.copy(
                otherExamsUpdatedAt = System.currentTimeMillis(),
                otherExamGrades = parsed.grades,
                otherExamSignUps = parsed.signUps
            )
        }
    }

    private fun buildFilteredSemesters(
        rawSemesters: List<AcademicSemester>,
        enrollmentYear: Int
    ): List<AcademicSemester> {
        val (y, m) = AcademicCalculator.currentYearAndMonth()
        return AcademicCalculator.filterSemestersByEnrollment(rawSemesters, enrollmentYear, y, m)
    }

    private fun findSemesterInfo(
        semesters: List<AcademicSemester>,
        semesterId: String,
        fallbackName: String
    ): AcademicSemester? = semesters.firstOrNull { it.id == semesterId }
        ?: if (fallbackName.isNotEmpty()) {
            val pair = AcademicCalculator.parseSemesterLabelStartAndTerm(fallbackName)
            if (pair != null) {
                AcademicSemester(
                    id = semesterId,
                    schoolYear = "${pair.first}-${pair.first + 1}",
                    termName = if (pair.second == 1) "秋季" else "春季",
                    displayName = fallbackName,
                    startYear = pair.first,
                    termIndex = pair.second
                )
            } else null
        } else null

    /**
     * 拉取并合并单个学期的多批次考试安排（通用批次 + 匹配课程批次），完成后即增量落盘。
     * 返回本次额外发起的非默认批次请求次数。
     */
    private suspend fun fetchAndMergeSemesterBatches(
        useWebvpn: Boolean,
        sessionCookies: String,
        entry: ExamEntryParseResult,
        targetSemId: String,
        targetSemName: String,
        semInfo: AcademicSemester?,
        allowAccountSwitch: Boolean,
        onProgress: (String) -> Unit
    ): Pair<AcademicLocalData, Int> {
        val resolvedName = semInfo?.displayName?.ifEmpty { targetSemName } ?: targetSemName
        val (nowY, nowM) = AcademicCalculator.currentYearAndMonth()
        val isHistorical = semInfo != null && AcademicCalculator.isHistoricalSemester(semInfo, nowY, nowM)

        // 先根据三层策略对所有批次分类，并把默认批次结果先增量保存
        val classified = entry.batches.map { b ->
            val decision = AcademicCalculator.classifyExamBatch(b, entry.enrolledCourses)
            b to decision
        }

        val initialBatches = classified.map { (b, d) ->
            b.copy(
                fetched = b.isDefault,
                autoSkipped = (d == BatchDecision.SKIP_UNMATCHED)
            )
        }
        val allExams = entry.defaultExams.map {
            it.copy(semesterId = targetSemId, semesterName = resolvedName.ifEmpty { it.semesterName })
        }.toMutableList()

        // 增量落盘默认批次 + 上课列表
        var mismatchTag = ""
        var saved = AcademicLocalStore.update(context) { cur ->
            val resolvedTag = try {
                verifyOrAdoptAccountTag(cur.accountTag, entry.accountTag, allowAccountSwitch)
            } catch (e: AccountMismatchException) {
                mismatchTag = e.newTag
                return@update cur
            }
            val newCache = SemesterExamCache(
                semesterId = targetSemId,
                semesterName = resolvedName,
                sealed = isHistorical && classified.none { (_, d) ->
                    d == BatchDecision.FETCH_GENERAL || d == BatchDecision.FETCH_MATCHED
                },
                updatedAt = System.currentTimeMillis(),
                enrolledCourses = entry.enrolledCourses,
                batches = initialBatches,
                exams = allExams.toList()
            )
            cur.copy(
                accountTag = resolvedTag,
                examTerms = upsertExamTerm(cur.examTerms, newCache)
            )
        }
        if (mismatchTag.isNotEmpty()) throw AccountMismatchException(mismatchTag)

        // 按需拉取第 1 层与第 2 层命中的非默认批次
        val toFetch = classified.filter { (_, d) ->
            d == BatchDecision.FETCH_GENERAL || d == BatchDecision.FETCH_MATCHED
        }
        var extraRequests = 0
        val currentBatches = initialBatches.toMutableList()

        for ((idx, pair) in toFetch.withIndex()) {
            val (batch, _) = pair
            onProgress("拉取 ${resolvedName.ifEmpty { "当前学期" }} 批次（${idx + 1}/${toFetch.size}）：${batch.name}")
            val encodedBatch = URLEncoder.encode(batch.id, "UTF-8")
            val bResp = performXhr(
                useWebvpn = useWebvpn,
                sessionCookies = sessionCookies,
                method = "GET",
                relativePath = "stdExamTable!examTable.action?examBatch.id=$encodedBatch",
                onProgress = onProgress
            )
            extraRequests++
            val batchExams = AcademicParser.parseExamBatchTableHtml(
                html = bResp.body,
                semesterId = targetSemId,
                semesterName = resolvedName,
                batchId = batch.id,
                batchName = batch.name
            )
            allExams.removeAll { it.batchId == batch.id }
            allExams.addAll(batchExams)
            val bIdx = currentBatches.indexOfFirst { it.id == batch.id }
            if (bIdx >= 0) {
                currentBatches[bIdx] = currentBatches[bIdx].copy(fetched = true, autoSkipped = false)
            }
            val allRequiredDone = idx == toFetch.lastIndex
            val cacheSnapshot = SemesterExamCache(
                semesterId = targetSemId,
                semesterName = resolvedName,
                sealed = isHistorical && allRequiredDone,
                updatedAt = System.currentTimeMillis(),
                enrolledCourses = entry.enrolledCourses,
                batches = currentBatches.toList(),
                exams = dedupeExams(allExams)
            )
            saved = AcademicLocalStore.update(context) { cur ->
                cur.copy(examTerms = upsertExamTerm(cur.examTerms, cacheSnapshot))
            }
        }
        return saved to extraRequests
    }

    /**
     * 轻量首发一键同步：
     * 1) 全部学年成绩（1 次）
     * 2) 校外资格考试（1 次）
     * 3) 当前学期考试安排（入口页 + 30 天内有效日历跳过 + 当前学期三层匹配批次）
     */
    suspend fun syncLightweight(
        enrollmentYear: Int,
        useWebvpn: Boolean,
        sessionCookies: String,
        allowAccountSwitch: Boolean = false,
        onProgress: (String) -> Unit
    ): AcademicSyncOutcome {
        val remainCd = cooldownRemainSeconds()
        if (remainCd > 0) return AcademicSyncOutcome.Cooldown(remainCd)
        if (sessionCookies.isEmpty()) {
            return AcademicSyncOutcome.SessionExpired(
                "尚未登录教务，请先前往网页登录",
                AcademicLocalStore.load(context)
            )
        }
        return syncMutex.withLock {
            cancelRequested = false
            try {
                fetchAndSaveGrades(useWebvpn, sessionCookies, allowAccountSwitch, onProgress)
                fetchAndSaveOtherExams(useWebvpn, sessionCookies, onProgress)

                onProgress("正在获取当前学期考试安排（3/3）…")
                val entryResp = performXhr(
                    useWebvpn = useWebvpn,
                    sessionCookies = sessionCookies,
                    method = "GET",
                    relativePath = "stdExamTable.action",
                    onProgress = onProgress
                )
                val entry = AcademicParser.parseExamEntryHtml(entryResp.body)
                val curSnapshot = AcademicLocalStore.load(context)
                val now = System.currentTimeMillis()
                val calendarValid = curSnapshot.semesters.isNotEmpty() &&
                    (now - curSnapshot.semesterCalendarUpdatedAt) < AcademicCalculator.SEMESTER_CALENDAR_TTL_MS

                var semesters = curSnapshot.semesters
                if (!calendarValid && entry.tagId.isNotEmpty()) {
                    onProgress("正在同步学期日历（30天缓存）…")
                    val calResp = performXhr(
                        useWebvpn = useWebvpn,
                        sessionCookies = sessionCookies,
                        method = "POST",
                        relativePath = "dataQuery.action?sf_request_type=ajax",
                        formBody = "tagId=${URLEncoder.encode(entry.tagId, "UTF-8")}&dataType=semesterCalendar",
                        onProgress = onProgress
                    )
                    val parsedSems = AcademicParser.parseSemesterCalendarJson(calResp.body)
                    val filtered = buildFilteredSemesters(parsedSems, enrollmentYear)
                    if (filtered.isNotEmpty()) {
                        semesters = filtered
                        AcademicLocalStore.update(context) { cur ->
                            cur.copy(
                                semesterCalendarUpdatedAt = System.currentTimeMillis(),
                                semesters = filtered
                            )
                        }
                    }
                } else if (semesters.isNotEmpty()) {
                    val filtered = buildFilteredSemesters(semesters, enrollmentYear)
                    if (filtered != semesters) {
                        semesters = filtered
                        AcademicLocalStore.update(context) { cur -> cur.copy(semesters = filtered) }
                    }
                }

                val targetSemId = entry.currentSemesterId.ifEmpty { semesters.firstOrNull()?.id ?: "current" }
                val semInfo = findSemesterInfo(semesters, targetSemId, entry.currentSemesterName)
                val (finalData, _) = fetchAndMergeSemesterBatches(
                    useWebvpn = useWebvpn,
                    sessionCookies = sessionCookies,
                    entry = entry,
                    targetSemId = targetSemId,
                    targetSemName = entry.currentSemesterName.ifEmpty { semInfo?.displayName ?: "当前学期" },
                    semInfo = semInfo,
                    allowAccountSwitch = allowAccountSwitch,
                    onProgress = onProgress
                )
                AcademicSyncOutcome.Success(
                    data = finalData,
                    summary = "同步完成：${finalData.grades.size} 条成绩、当前学期已更新"
                )
            } catch (_: RateLimitTriggeredException) {
                val until = System.currentTimeMillis() + AcademicCalculator.RATE_LIMIT_COOLDOWN_MS
                settings.academicCooldownUntil = until
                invalidateWarm()
                AcademicSyncOutcome.RateLimited(60)
            } catch (e: SessionExpiredException) {
                AcademicSyncOutcome.SessionExpired(e.message ?: "会话已过期", AcademicLocalStore.load(context))
            } catch (e: AccountMismatchException) {
                AcademicSyncOutcome.AccountMismatch(e.newTag, AcademicLocalStore.load(context))
            } catch (_: CancellationException) {
                AcademicSyncOutcome.Cancelled(AcademicLocalStore.load(context), "已暂停同步，已获取数据已保留")
            } catch (e: Exception) {
                AcademicSyncOutcome.Failed(e.message ?: "同步失败", AcademicLocalStore.load(context))
            }
        }
    }

    /** 按需拉取指定学期考试安排（利用 30 天日历缓存跳过入口页与日历接口） */
    suspend fun syncSingleSemester(
        semesterId: String,
        enrollmentYear: Int,
        useWebvpn: Boolean,
        sessionCookies: String,
        allowAccountSwitch: Boolean = false,
        onProgress: (String) -> Unit
    ): AcademicSyncOutcome {
        val remainCd = cooldownRemainSeconds()
        if (remainCd > 0) return AcademicSyncOutcome.Cooldown(remainCd)
        if (sessionCookies.isEmpty()) {
            return AcademicSyncOutcome.SessionExpired(
                "尚未登录教务，请先前往网页登录",
                AcademicLocalStore.load(context)
            )
        }
        return syncMutex.withLock {
            cancelRequested = false
            try {
                val snapshot = AcademicLocalStore.load(context)
                val semInfo = snapshot.semesters.firstOrNull { it.id == semesterId }
                val label = semInfo?.displayName ?: semesterId
                onProgress("正在切至 $label 拉取考试安排…")
                // 仅提交 semester.id，不带旧 examBatch.id
                val resp = performXhr(
                    useWebvpn = useWebvpn,
                    sessionCookies = sessionCookies,
                    method = "POST",
                    relativePath = "stdExamTable.action",
                    formBody = "semester.id=${URLEncoder.encode(semesterId, "UTF-8")}",
                    onProgress = onProgress
                )
                val entry = AcademicParser.parseExamEntryHtml(resp.body)
                val (finalData, _) = fetchAndMergeSemesterBatches(
                    useWebvpn = useWebvpn,
                    sessionCookies = sessionCookies,
                    entry = entry,
                    targetSemId = semesterId,
                    targetSemName = label,
                    semInfo = semInfo,
                    allowAccountSwitch = allowAccountSwitch,
                    onProgress = onProgress
                )
                AcademicSyncOutcome.Success(finalData, "已拉取 $label 考试安排")
            } catch (_: RateLimitTriggeredException) {
                settings.academicCooldownUntil = System.currentTimeMillis() + AcademicCalculator.RATE_LIMIT_COOLDOWN_MS
                invalidateWarm()
                AcademicSyncOutcome.RateLimited(60)
            } catch (e: SessionExpiredException) {
                AcademicSyncOutcome.SessionExpired(e.message ?: "会话已过期", AcademicLocalStore.load(context))
            } catch (e: AccountMismatchException) {
                AcademicSyncOutcome.AccountMismatch(e.newTag, AcademicLocalStore.load(context))
            } catch (_: CancellationException) {
                AcademicSyncOutcome.Cancelled(AcademicLocalStore.load(context), "已暂停拉取，已保存当前进度")
            } catch (e: Exception) {
                AcademicSyncOutcome.Failed(e.message ?: "拉取失败", AcademicLocalStore.load(context))
            }
        }
    }

    /** 第 3 层人工查漏兜底：点拉指定单个批次 */
    suspend fun syncSingleBatch(
        semesterId: String,
        batchId: String,
        useWebvpn: Boolean,
        sessionCookies: String,
        onProgress: (String) -> Unit
    ): AcademicSyncOutcome {
        val remainCd = cooldownRemainSeconds()
        if (remainCd > 0) return AcademicSyncOutcome.Cooldown(remainCd)
        if (sessionCookies.isEmpty()) {
            return AcademicSyncOutcome.SessionExpired(
                "尚未登录教务，请先前往网页登录",
                AcademicLocalStore.load(context)
            )
        }
        return syncMutex.withLock {
            cancelRequested = false
            try {
                val snapshot = AcademicLocalStore.load(context)
                val termCache = snapshot.examTerms.firstOrNull { it.semesterId == semesterId }
                val batchName = termCache?.batches?.firstOrNull { it.id == batchId }?.name ?: "批次"
                val semName = termCache?.semesterName ?: ""
                onProgress("正在手动拉取批次：$batchName…")

                val resp = performXhr(
                    useWebvpn = useWebvpn,
                    sessionCookies = sessionCookies,
                    method = "GET",
                    relativePath = "stdExamTable!examTable.action?examBatch.id=${URLEncoder.encode(batchId, "UTF-8")}",
                    onProgress = onProgress
                )
                val parsedExams = AcademicParser.parseExamBatchTableHtml(
                    html = resp.body,
                    semesterId = semesterId,
                    semesterName = semName,
                    batchId = batchId,
                    batchName = batchName
                )
                val updated = AcademicLocalStore.update(context) { cur ->
                    val existing = cur.examTerms.firstOrNull { it.semesterId == semesterId }
                        ?: SemesterExamCache(semesterId = semesterId, semesterName = semName)
                    val mergedBatches = existing.batches.map { b ->
                        if (b.id == batchId) b.copy(fetched = true, autoSkipped = false) else b
                    }
                    val mergedExams = dedupeExams(
                        existing.exams.filterNot { it.batchId == batchId } + parsedExams
                    )
                    val nextTerm = existing.copy(
                        updatedAt = System.currentTimeMillis(),
                        batches = mergedBatches,
                        exams = mergedExams
                    )
                    cur.copy(examTerms = upsertExamTerm(cur.examTerms, nextTerm))
                }
                AcademicSyncOutcome.Success(updated, "已补充批次「$batchName」（${parsedExams.size} 场）")
            } catch (_: RateLimitTriggeredException) {
                settings.academicCooldownUntil = System.currentTimeMillis() + AcademicCalculator.RATE_LIMIT_COOLDOWN_MS
                invalidateWarm()
                AcademicSyncOutcome.RateLimited(60)
            } catch (e: SessionExpiredException) {
                AcademicSyncOutcome.SessionExpired(e.message ?: "会话已过期", AcademicLocalStore.load(context))
            } catch (_: CancellationException) {
                AcademicSyncOutcome.Cancelled(AcademicLocalStore.load(context), "已暂停拉取")
            } catch (e: Exception) {
                AcademicSyncOutcome.Failed(e.message ?: "拉取失败", AcademicLocalStore.load(context))
            }
        }
    }

    /**
     * 低频补齐历年未封存历史学期考试安排：
     * - 仅遍历 [enrollmentYear, currentTerm) 中未 sealed 的历史学期；
     * - WebVPN 模式下每满 12 次请求自动暂停分段，交由用户确认继续。
     */
    suspend fun backfillHistoricalExams(
        enrollmentYear: Int,
        useWebvpn: Boolean,
        sessionCookies: String,
        allowAccountSwitch: Boolean = false,
        onProgress: (String) -> Unit
    ): AcademicSyncOutcome {
        val remainCd = cooldownRemainSeconds()
        if (remainCd > 0) return AcademicSyncOutcome.Cooldown(remainCd)
        if (sessionCookies.isEmpty()) {
            return AcademicSyncOutcome.SessionExpired(
                "尚未登录教务，请先前往网页登录",
                AcademicLocalStore.load(context)
            )
        }
        return syncMutex.withLock {
            cancelRequested = false
            var requestsInSegment = 0
            try {
                var snapshot = AcademicLocalStore.load(context)
                val now = System.currentTimeMillis()
                val calendarValid = snapshot.semesters.isNotEmpty() &&
                    (now - snapshot.semesterCalendarUpdatedAt) < AcademicCalculator.SEMESTER_CALENDAR_TTL_MS
                if (!calendarValid) {
                    onProgress("正在初始化入学年份学期范围…")
                    val entryResp = performXhr(
                        useWebvpn = useWebvpn,
                        sessionCookies = sessionCookies,
                        method = "GET",
                        relativePath = "stdExamTable.action",
                        onProgress = onProgress
                    )
                    requestsInSegment++
                    val entry = AcademicParser.parseExamEntryHtml(entryResp.body)
                    if (entry.tagId.isNotEmpty()) {
                        val calResp = performXhr(
                            useWebvpn = useWebvpn,
                            sessionCookies = sessionCookies,
                            method = "POST",
                            relativePath = "dataQuery.action?sf_request_type=ajax",
                            formBody = "tagId=${URLEncoder.encode(entry.tagId, "UTF-8")}&dataType=semesterCalendar",
                            onProgress = onProgress
                        )
                        requestsInSegment++
                        val filtered = buildFilteredSemesters(
                            AcademicParser.parseSemesterCalendarJson(calResp.body),
                            enrollmentYear
                        )
                        if (filtered.isNotEmpty()) {
                            snapshot = AcademicLocalStore.update(context) { cur ->
                                cur.copy(
                                    semesterCalendarUpdatedAt = System.currentTimeMillis(),
                                    semesters = filtered
                                )
                            }
                        }
                    }
                }

                val filteredAll = buildFilteredSemesters(snapshot.semesters, enrollmentYear)
                val (nowY, nowM) = AcademicCalculator.currentYearAndMonth()
                val cacheMap = snapshot.examTerms.associateBy { it.semesterId }
                val pending = filteredAll.filter { sem ->
                    AcademicCalculator.isHistoricalSemester(sem, nowY, nowM) &&
                        cacheMap[sem.id]?.sealed != true
                }
                if (pending.isEmpty()) {
                    return@withLock AcademicSyncOutcome.Success(snapshot, "全部历年学期已封存完成")
                }

                var latest = snapshot
                for (i in pending.indices) {
                    val sem = pending[i]
                    if (useWebvpn && requestsInSegment >= AcademicCalculator.WEBVPN_BACKFILL_SEGMENT_LIMIT) {
                        return@withLock AcademicSyncOutcome.PausedForSegment(
                            data = latest,
                            requestsDone = requestsInSegment,
                            remainingSemesters = pending.size - i,
                            nextSemesterName = sem.displayName
                        )
                    }
                    onProgress("补齐历年考试（${i + 1}/${pending.size}）：${sem.displayName}")
                    val resp = performXhr(
                        useWebvpn = useWebvpn,
                        sessionCookies = sessionCookies,
                        method = "POST",
                        relativePath = "stdExamTable.action",
                        formBody = "semester.id=${URLEncoder.encode(sem.id, "UTF-8")}",
                        onProgress = onProgress
                    )
                    requestsInSegment++
                    val entry = AcademicParser.parseExamEntryHtml(resp.body)
                    val (updatedData, extraReqs) = fetchAndMergeSemesterBatches(
                        useWebvpn = useWebvpn,
                        sessionCookies = sessionCookies,
                        entry = entry,
                        targetSemId = sem.id,
                        targetSemName = sem.displayName,
                        semInfo = sem,
                        allowAccountSwitch = allowAccountSwitch,
                        onProgress = onProgress
                    )
                    requestsInSegment += extraReqs
                    latest = updatedData
                }
                AcademicSyncOutcome.Success(latest, "已完成 ${pending.size} 个历史学期的考试补齐与封存")
            } catch (_: RateLimitTriggeredException) {
                settings.academicCooldownUntil = System.currentTimeMillis() + AcademicCalculator.RATE_LIMIT_COOLDOWN_MS
                invalidateWarm()
                AcademicSyncOutcome.RateLimited(60)
            } catch (e: SessionExpiredException) {
                AcademicSyncOutcome.SessionExpired(e.message ?: "会话已过期", AcademicLocalStore.load(context))
            } catch (e: AccountMismatchException) {
                AcademicSyncOutcome.AccountMismatch(e.newTag, AcademicLocalStore.load(context))
            } catch (_: CancellationException) {
                AcademicSyncOutcome.Cancelled(AcademicLocalStore.load(context), "已暂停历史补齐，已完成学期已封存")
            } catch (e: Exception) {
                AcademicSyncOutcome.Failed(e.message ?: "历史补齐失败", AcademicLocalStore.load(context))
            }
        }
    }

    private fun upsertExamTerm(
        existing: List<SemesterExamCache>,
        item: SemesterExamCache
    ): List<SemesterExamCache> {
        val list = existing.toMutableList()
        val idx = list.indexOfFirst { it.semesterId == item.semesterId }
        if (idx >= 0) list[idx] = item else list.add(item)
        return list
    }

    private fun dedupeExams(list: List<EamsExamRecord>): List<EamsExamRecord> =
        list.distinctBy { "${it.semesterId}|${it.batchId}|${it.courseNo}|${it.courseName}|${it.rawDateTime}" }
}
