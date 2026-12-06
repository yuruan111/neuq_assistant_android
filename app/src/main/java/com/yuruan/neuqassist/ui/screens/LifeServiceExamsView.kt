package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.data.AcademicCalculator
import com.yuruan.neuqassist.data.AcademicLocalData
import com.yuruan.neuqassist.data.AcademicSemester
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.ExamBatchInfo
import com.yuruan.neuqassist.data.ExamScheduleBridge
import com.yuruan.neuqassist.data.ExamSyncState
import com.yuruan.neuqassist.data.SemesterExamCache
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.data.UnifiedExamItem
import com.yuruan.neuqassist.ui.ChipRow
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.EmptyState
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.StatusBadge
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import java.util.Date

/**
 * 考试安排子视图：
 * - 当前学期 + 历史学期按需切换与点拉（含已封存 / 未拉取标注）
 * - 「课表待更新」横幅一键同步考场/座位与备注更新
 * - 教务考试与自定义考试混合按时间排序展示
 * - 底部折叠展示「本学期全部批次（已拉 X / 共 Y 个）」第 3 层人工查漏兜底
 */
@Composable
fun LifeServiceExamsView(
    data: AcademicLocalData,
    enrollmentYear: Int,
    termStartDate: Date,
    timeSlots: List<TimeSlot>,
    scheduleCourses: List<CourseItem>,
    syncBusy: Boolean,
    selectedSemesterId: String,
    onSelectSemester: (String) -> Unit,
    onFetchSemester: (String) -> Unit,
    onFetchBatch: (semesterId: String, batchId: String) -> Unit,
    onAddCustomExam: (defaultSemesterLabel: String) -> Unit,
    onEditCustomExam: (customId: String) -> Unit,
    onEditEamsNote: (UnifiedExamItem) -> Unit,
    onOpenScheduleSheet: (UnifiedExamItem) -> Unit,
    onOpenBatchScheduleSheet: (List<UnifiedExamItem>, String) -> Unit,
    onBatchSyncUpdates: (List<CourseItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    var batchesExpanded by remember { mutableStateOf(false) }

    val cacheBySemId = remember(data.examTerms) { data.examTerms.associateBy { it.semesterId } }

    // 组合来自学期日历的学期列表与已缓存的学期（保证无网络/未刷日历时仍可查看已缓存内容）
    val semesters: List<AcademicSemester> = remember(data.semesters, data.examTerms, enrollmentYear) {
        val (nowY, nowM) = AcademicCalculator.currentYearAndMonth()
        val fromCal = AcademicCalculator.filterSemestersByEnrollment(data.semesters, enrollmentYear, nowY, nowM)
        if (fromCal.isNotEmpty()) {
            fromCal
        } else {
            data.examTerms.map { t ->
                val pair = AcademicCalculator.parseSemesterLabelStartAndTerm(t.semesterName)
                AcademicSemester(
                    id = t.semesterId,
                    schoolYear = pair?.let { "${it.first}-${it.first + 1}" } ?: "",
                    termName = pair?.let { if (it.second == 1) "秋季" else "春季" } ?: "",
                    displayName = t.semesterName.ifEmpty { t.semesterId },
                    startYear = pair?.first ?: 0,
                    termIndex = pair?.second ?: 0
                )
            }
        }
    }

    val activeSem = semesters.firstOrNull { it.id == selectedSemesterId } ?: semesters.firstOrNull()
    val activeSemId = activeSem?.id ?: ""
    val activeSemLabel = activeSem?.displayName ?: ""
    val activeCache: SemesterExamCache? = cacheBySemId[activeSemId]

    val unifiedExams = remember(
        activeCache,
        data.customExams,
        data.examNotes,
        activeSemLabel
    ) {
        ExamScheduleBridge.buildUnifiedExams(
            termCache = activeCache,
            customExams = data.customExams,
            notes = data.examNotes,
            selectedSemesterLabel = activeSemLabel
        )
    }

    val pendingUpdateDrafts = remember(unifiedExams, termStartDate, timeSlots, scheduleCourses) {
        ExamScheduleBridge.findPendingUpdateDrafts(unifiedExams, termStartDate, timeSlots, scheduleCourses)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
    ) {
        // 待更新横幅（教务公布真实考场/座位或修改备注后）
        if (pendingUpdateDrafts.isNotEmpty()) {
            StatusBanner(
                kind = StatusKind.Warning,
                text = "有 ${pendingUpdateDrafts.size} 场已入课表的考试信息已变更（考场/座位或备注），待同步更新",
                actionLabel = "全部同步",
                onAction = {
                    onBatchSyncUpdates(pendingUpdateDrafts.map { it.course })
                }
            )
        }

        // 横向学期选择芯片
        if (semesters.isNotEmpty()) {
            val semChipLabels = semesters.map { sem ->
                val c = cacheBySemId[sem.id]
                val gradeTag = AcademicCalculator.gradeTagForSemester(sem.startYear, sem.termIndex, enrollmentYear)
                val baseName = if (gradeTag.isNotEmpty()) "${sem.displayName}($gradeTag)" else sem.displayName
                when {
                    c == null -> "$baseName · 未拉取"
                    c.sealed -> "$baseName · 已封存"
                    else -> baseName
                }
            }
            val selIdx = semesters.indexOfFirst { it.id == activeSemId }.coerceAtLeast(0)
            ChipRow(
                items = semChipLabels,
                selectedIndex = selIdx,
                onSelect = { idx -> semesters.getOrNull(idx)?.let { onSelectSemester(it.id) } },
                variant = ChipVariant.Soft
            )
        }

        // 操作栏：新增自定义考试 + 批量加入课表 + 按需拉取
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            GhostButton(
                text = "+ 新增自定义考试",
                onClick = { onAddCustomExam(activeSemLabel) },
                compact = true,
                modifier = Modifier.weight(1f)
            )
            if (unifiedExams.isNotEmpty()) {
                GhostButton(
                    text = "批量加入课表",
                    onClick = { onOpenBatchScheduleSheet(unifiedExams, activeSemLabel) },
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 未拉取学期按需拉取引导卡片（或已拉取学期的按需重刷操作）
        if (activeSem != null && activeCache == null) {
            AppGlassCard {
                Text(
                    text = "${activeSem.displayName} 尚未拉取教务考试安排",
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(AppSpace.Space1))
                Text(
                    text = "为避免触发教务限流，历史学期采用按需拉取；拉取后完整结果将封存在本机。",
                    fontSize = AppFontSize.Caption,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(AppSpace.Space3))
                PrimaryButton(
                    text = "按需拉取该学期",
                    onClick = { onFetchSemester(activeSem.id) },
                    enabled = !syncBusy
                )
            }
        } else if (activeSem == null && data.customExams.isEmpty()) {
            AppGlassCard {
                EmptyState(
                    title = "暂无考试安排记录",
                    subtitle = "可点击右上角刷新同步当前学期，或点击上方「+ 新增自定义考试」"
                )
                PrimaryButton(
                    text = "同步当前学期考试",
                    onClick = {
                        if (activeSemId.isNotEmpty()) onFetchSemester(activeSemId)
                    },
                    enabled = !syncBusy && activeSemId.isNotEmpty()
                )
            }
        }

        // 考试卡片列表
        if (unifiedExams.isEmpty() && activeCache != null) {
            AppGlassCard {
                EmptyState(
                    title = "当前已匹配批次暂无考试",
                    subtitle = "若教务中存在特殊命名的单科批次，可展开下方全部批次列表手动点拉查漏"
                )
            }
        } else {
            unifiedExams.forEach { exam ->
                val syncState = ExamScheduleBridge.resolveExamSyncState(
                    exam = exam,
                    termStartDate = termStartDate,
                    timeSlots = timeSlots,
                    existingCourses = scheduleCourses
                )
                ExamItemCard(
                    exam = exam,
                    syncState = syncState,
                    onNoteOrEdit = {
                        if (exam.isCustom) {
                            onEditCustomExam(exam.customId)
                        } else {
                            onEditEamsNote(exam)
                        }
                    },
                    onAddOrUpdateSchedule = { onOpenScheduleSheet(exam) }
                )
            }
        }

        // 第 3 层人工查漏兜底：折叠展示本学期全部批次
        if (activeCache != null && activeCache.batches.isNotEmpty()) {
            val fetchedCount = activeCache.batches.count { it.fetched }
            val totalCount = activeCache.batches.size
            AppGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { batchesExpanded = !batchesExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "本学期全部批次（已拉 $fetchedCount / 共 $totalCount 个）",
                            fontSize = AppFontSize.Body,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "未自动命中的特殊命名单科批次，可在此点拉查漏",
                            fontSize = AppFontSize.Micro,
                            color = colors.textTertiary
                        )
                    }
                    Text(
                        text = if (batchesExpanded) "收起" else "展开",
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }

                if (batchesExpanded) {
                    Spacer(modifier = Modifier.height(AppSpace.Space2))
                    HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(AppSpace.Space2))
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                        activeCache.batches.forEach { batch ->
                            BatchRow(
                                batch = batch,
                                busy = syncBusy,
                                onFetch = { onFetchBatch(activeCache.semesterId, batch.id) }
                            )
                        }
                        GhostButton(
                            text = "重新扫描当前学期批次列表",
                            onClick = { onFetchSemester(activeCache.semesterId) },
                            enabled = !syncBusy,
                            compact = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamItemCard(
    exam: UnifiedExamItem,
    syncState: ExamSyncState,
    onNoteOrEdit: () -> Unit,
    onAddOrUpdateSchedule: () -> Unit
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val timeDisplay = when {
        exam.examDate.isNotEmpty() && exam.examTime.isNotEmpty() -> "${exam.examDate} ${exam.examTime}"
        exam.rawDateTime.isNotEmpty() -> exam.rawDateTime
        else -> "时间待定"
    }
    val placeDisplay = ExamScheduleBridge.formatExamPosition(exam.room, exam.seat)

    AppGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                Text(
                    text = exam.name,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space1),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (exam.category.isNotEmpty()) {
                        StatusBadge(
                            text = exam.category,
                            bgColor = colors.surfaceSubtle,
                            textColor = colors.textSecondary
                        )
                    }
                    if (exam.isCustom) {
                        StatusBadge(
                            text = "自定义",
                            bgColor = colors.infoBg,
                            textColor = colors.info
                        )
                    }
                    when (syncState) {
                        ExamSyncState.UP_TO_DATE -> StatusBadge(
                            text = "已入课表",
                            bgColor = colors.successBg,
                            textColor = colors.success
                        )
                        ExamSyncState.NEEDS_UPDATE -> StatusBadge(
                            text = "课表待更新",
                            bgColor = colors.warningBg,
                            textColor = colors.warning
                        )
                        ExamSyncState.NOT_ADDED -> Unit
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(AppSpace.Space2))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            InfoLine("时间", timeDisplay)
            InfoLine("考场", placeDisplay)
            if (exam.status.isNotEmpty()) InfoLine("状态", exam.status)
            if (exam.otherNote.isNotEmpty()) InfoLine("教务说明", exam.otherNote)
            if (exam.userNote.isNotEmpty()) InfoLine("自由备注", exam.userNote, highlight = true)
        }

        Spacer(modifier = Modifier.height(AppSpace.Space3))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            GhostButton(
                text = if (exam.isCustom) "编辑" else if (exam.userNote.isNotEmpty()) "编辑备注" else "添加备注",
                onClick = onNoteOrEdit,
                compact = true,
                modifier = Modifier.weight(1f)
            )
            val actionLabel = when (syncState) {
                ExamSyncState.NOT_ADDED -> "加入课表"
                ExamSyncState.NEEDS_UPDATE -> "更新课表"
                ExamSyncState.UP_TO_DATE -> "调整/移出课表"
            }
            if (syncState == ExamSyncState.NEEDS_UPDATE) {
                PrimaryButton(
                    text = actionLabel,
                    onClick = onAddOrUpdateSchedule,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            } else {
                val shape = RoundedCornerShape(AppRadius.Lg)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(shape)
                        .background(
                            if (syncState == ExamSyncState.UP_TO_DATE) colors.surfaceSubtle else primary.copy(
                                alpha = if (colors.isDark) 0.20f else 0.12f
                            ),
                            shape
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (syncState == ExamSyncState.UP_TO_DATE) colors.lineStrong else primary.copy(alpha = 0.4f)
                            ),
                            shape
                        )
                        .clickable(onClick = onAddOrUpdateSchedule)
                        .padding(horizontal = AppSpace.Space2),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.SemiBold,
                        color = if (syncState == ExamSyncState.UP_TO_DATE) colors.textPrimary else primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, highlight: Boolean = false) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = AppFontSize.Caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(top = 1.dp)
        )
        Text(
            text = value,
            fontSize = AppFontSize.Caption,
            fontWeight = if (highlight) FontWeight.Medium else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.primary else colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BatchRow(
    batch: ExamBatchInfo,
    busy: Boolean,
    onFetch: () -> Unit
) {
    val colors = LocalAppColors.current
    val tag = when {
        batch.isDefault -> "默认"
        batch.fetched -> "已拉取"
        batch.autoSkipped -> "已跳过"
        else -> "未拉取"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = batch.name,
                fontSize = AppFontSize.Caption,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(text = tag, fontSize = AppFontSize.Micro, color = colors.textTertiary)
        }
        GhostButton(
            text = if (batch.fetched) "重拉" else "点拉",
            onClick = onFetch,
            enabled = !busy,
            compact = true,
            fillMaxWidth = false
        )
    }
}
