package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.data.AcademicCalculator
import com.yuruan.neuqassist.data.AcademicLocalData
import com.yuruan.neuqassist.data.GradeRecord
import com.yuruan.neuqassist.data.OtherExamGrade
import com.yuruan.neuqassist.data.OtherExamSignUp
import com.yuruan.neuqassist.data.ScoreTier
import com.yuruan.neuqassist.ui.AppTextField
import com.yuruan.neuqassist.ui.Chip
import com.yuruan.neuqassist.ui.ChipRow
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.EmptyState
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.StatusBadge
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import java.util.Locale

/**
 * 成绩查询与校外考试本地视图（纯本地筛选统计，严禁外发）。
 */
@Composable
fun LifeServiceGradesView(
    data: AcademicLocalData,
    enrollmentYear: Int,
    onRequestSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary

    var selectedSemIndex by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyRetake by remember { mutableStateOf(false) }
    var expandedKey by remember { mutableStateOf("") }

    val distinctSemesters = remember(data.grades) {
        data.grades.map { it.semester.ifEmpty { "其他学期" } }
            .distinct()
            .sortedWith(
                compareByDescending<String> {
                    AcademicCalculator.parseSemesterLabelStartAndTerm(it)?.first ?: -1
                }.thenByDescending {
                    AcademicCalculator.parseSemesterLabelStartAndTerm(it)?.second ?: 0
                }.thenByDescending { it }
            )
    }

    val filterLabels = remember(distinctSemesters, enrollmentYear) {
        listOf("全部学期") + distinctSemesters.map { sem ->
            val pair = AcademicCalculator.parseSemesterLabelStartAndTerm(sem)
            val tag = if (pair != null && pair.second in 1..2) {
                AcademicCalculator.gradeTagForSemester(pair.first, pair.second, enrollmentYear)
            } else ""
            if (tag.isNotEmpty()) "$sem ($tag)" else sem
        }
    }

    val safeSemIndex = selectedSemIndex.coerceIn(0, maxOf(0, filterLabels.lastIndex))
    val activeSemester = if (safeSemIndex == 0) "" else distinctSemesters.getOrNull(safeSemIndex - 1) ?: ""

    val filteredGrades = remember(data.grades, activeSemester, searchQuery, onlyRetake) {
        val q = searchQuery.trim().lowercase()
        data.grades.filter { g ->
            val semOk = activeSemester.isEmpty() || g.semester.ifEmpty { "其他学期" } == activeSemester
            val kwOk = q.isEmpty() ||
                g.courseName.lowercase().contains(q) ||
                g.courseCode.lowercase().contains(q) ||
                g.courseCategory.lowercase().contains(q)
            val retakeText = "${g.examStatus} ${g.makeupWeightedScore} ${g.remark}"
            val retakeOk = !onlyRetake || retakeText.contains("补考") || retakeText.contains("重修")
            semOk && kwOk && retakeOk
        }
    }

    val stats = remember(filteredGrades) { AcademicCalculator.computeGradeStats(filteredGrades) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
    ) {
        // 顶部 GPA 与筛选统计玻璃卡
        AppGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space3)
            ) {
                MetricBox(
                    label = "官方总平均绩点",
                    value = data.officialGpa.ifEmpty { "--" },
                    accent = true,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    label = "校内专用绩点",
                    value = data.campusGpa.ifEmpty { "--" },
                    accent = false,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(AppSpace.Space3))
            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(AppSpace.Space2))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallMetric("课程数", "${stats.count}")
                SmallMetric("通过学分", formatNumber(stats.passedCredits))
                SmallMetric("总学分", formatNumber(stats.totalCredits))
                SmallMetric(
                    "估算均绩",
                    stats.estimatedGpa?.let { String.format(Locale.US, "%.2f", it) } ?: "--"
                )
            }
            Spacer(modifier = Modifier.height(AppSpace.Space1))
            Text(
                text = "估算均绩基于当前筛选结果按学分加权本地计算，实际请以教务官方为准",
                fontSize = AppFontSize.Micro,
                color = colors.textTertiary
            )
        }

        if (data.grades.isEmpty()) {
            AppGlassCard {
                EmptyState(
                    title = "暂无本地成绩记录",
                    subtitle = "点击右上角刷新即可通过 1 次教务请求获取全部学年成绩"
                )
                PrimaryButton(text = "同步教务学业数据", onClick = onRequestSync)
            }
            return@Column
        }

        // 横向学年学期筛选芯片 + 关键词搜索 + 补考/重修快捷筛选
        ChipRow(
            items = filterLabels,
            selectedIndex = safeSemIndex,
            onSelect = { selectedSemIndex = it },
            variant = ChipVariant.Soft
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            AppTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "搜索课程名 / 代码 / 类别",
                modifier = Modifier.weight(1f)
            )
            Chip(
                item = "补考/重修",
                selected = onlyRetake,
                onClick = { onlyRetake = !onlyRetake },
                variant = ChipVariant.Soft
            )
        }

        if (filteredGrades.isEmpty()) {
            EmptyState(title = "当前筛选条件下无匹配成绩")
        } else {
            filteredGrades.forEachIndexed { idx, rec ->
                val itemKey = "${rec.semester}|${rec.courseCode}|${rec.courseNo}|${rec.courseName}|$idx"
                GradeItemCard(
                    record = rec,
                    expanded = expandedKey == itemKey,
                    onToggle = {
                        expandedKey = if (expandedKey == itemKey) "" else itemKey
                    }
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, fontSize = AppFontSize.Micro, color = colors.textSecondary)
        Text(
            text = value,
            fontSize = AppFontSize.Title,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) primary else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmallMetric(label: String, value: String) {
    val colors = LocalAppColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = AppFontSize.Body,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Text(
            text = label,
            fontSize = AppFontSize.Micro,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun GradeItemCard(
    record: GradeRecord,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalAppColors.current
    val tier = AcademicCalculator.classifyScoreTier(record.finalScore, record.gpa, record.examStatus)
    val (scoreBg, scoreFg) = when (tier) {
        ScoreTier.EXCELLENT -> colors.successBg to colors.success
        ScoreTier.PASS -> colors.infoBg to colors.info
        ScoreTier.FAIL -> colors.dangerBg to colors.danger
        ScoreTier.NEUTRAL -> colors.surfaceSubtle to colors.textSecondary
    }
    val scoreDisplay = record.finalScore.ifEmpty {
        record.regularScore.ifEmpty { record.gpa.ifEmpty { "--" } }
    }

    AppGlassCard(
        onClick = onToggle,
        padding = PaddingValues(AppSpace.Space3)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = record.courseName,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = listOfNotNull(
                    record.semester.takeIf { it.isNotEmpty() },
                    record.creditsText.takeIf { it.isNotEmpty() }?.let { "${it}学分" },
                    record.courseCategory.takeIf { it.isNotEmpty() },
                    record.gpa.takeIf { it.isNotEmpty() }?.let { "绩点 $it" }
                )
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        fontSize = AppFontSize.Micro,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusBadge(text = scoreDisplay, bgColor = scoreBg, textColor = scoreFg)
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(AppSpace.Space2))
            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(AppSpace.Space2))
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)) {
                DetailLine("课程代码 / 序号", listOf(record.courseCode, record.courseNo).filter { it.isNotEmpty() }.joinToString(" / "))
                DetailLine("是否选修", record.isElective)
                DetailLine("总评成绩", record.regularScore)
                DetailLine("补考加权总成绩", record.makeupWeightedScore)
                DetailLine("最终成绩", record.finalScore)
                DetailLine("绩点", record.gpa)
                DetailLine("考试情况", record.examStatus)
                DetailLine("备注", record.remark)
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = AppFontSize.Caption, color = colors.textTertiary)
        Text(
            text = value,
            fontSize = AppFontSize.Caption,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary
        )
    }
}

/**
 * 校外（资格）考试成绩与报名记录子视图
 */
@Composable
fun LifeServiceOtherExamsView(
    data: AcademicLocalData,
    onRequestSync: () -> Unit,
    onRecordToExamSchedule: (subjectName: String, semester: String, examDate: String, remark: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
    ) {
        if (data.otherExamGrades.isEmpty() && data.otherExamSignUps.isEmpty()) {
            AppGlassCard {
                EmptyState(
                    title = "暂无校外资格考试记录",
                    subtitle = "刷新后自动获取四六级/计算机等级等校外考试成绩与报名记录"
                )
                PrimaryButton(text = "立即同步", onClick = onRequestSync)
            }
            return@Column
        }

        if (data.otherExamGrades.isNotEmpty()) {
            Text(
                text = "资格考试成绩（${data.otherExamGrades.size}）",
                fontSize = AppFontSize.Caption,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = AppSpace.Space1)
            )
            data.otherExamGrades.forEach { g ->
                OtherGradeCard(g)
            }
        }

        if (data.otherExamSignUps.isNotEmpty()) {
            Text(
                text = "资格考试报名记录（${data.otherExamSignUps.size}）",
                fontSize = AppFontSize.Caption,
                fontWeight = FontWeight.Bold,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = AppSpace.Space1)
            )
            data.otherExamSignUps.forEach { s ->
                OtherSignUpCard(
                    signUp = s,
                    onAddToSchedule = {
                        val (d, _) = AcademicCalculator.normalizeExamDateAndTime(s.examDate)
                        val noteParts = listOfNotNull(
                            s.status.takeIf { it.isNotEmpty() }?.let { "报名状态：$it" },
                            s.remark.takeIf { it.isNotEmpty() }
                        ).joinToString("；")
                        onRecordToExamSchedule(s.subjectName, s.semester, d, noteParts)
                    }
                )
            }
        }
    }
}

@Composable
private fun OtherGradeCard(grade: OtherExamGrade) {
    val colors = LocalAppColors.current
    val passed = grade.passed.contains("是") ||
        grade.passed.contains("通过") ||
        grade.passed.contains("合格")
    val notPassed = grade.passed.contains("否") ||
        grade.passed.contains("未通过") ||
        grade.passed.contains("不合格")
    val (badgeBg, badgeFg) = when {
        passed -> colors.successBg to colors.success
        notPassed -> colors.dangerBg to colors.danger
        else -> colors.infoBg to colors.info
    }
    AppGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = grade.subjectName,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                val sub = listOfNotNull(
                    grade.semester.takeIf { it.isNotEmpty() },
                    grade.score.takeIf { it.isNotEmpty() }?.let { "成绩：$it" }
                ).joinToString(" · ")
                if (sub.isNotEmpty()) {
                    Text(text = sub, fontSize = AppFontSize.Caption, color = colors.textSecondary)
                }
            }
            StatusBadge(
                text = grade.passed.ifEmpty { grade.score.ifEmpty { "已记录" } },
                bgColor = badgeBg,
                textColor = badgeFg
            )
        }
    }
}

@Composable
private fun OtherSignUpCard(
    signUp: OtherExamSignUp,
    onAddToSchedule: () -> Unit
) {
    val colors = LocalAppColors.current
    AppGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = signUp.subjectName,
                    fontSize = AppFontSize.Body,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                val meta = listOfNotNull(
                    signUp.semester.takeIf { it.isNotEmpty() },
                    signUp.examDate.takeIf { it.isNotEmpty() }?.let { "日期：$it" },
                    signUp.remark.takeIf { it.isNotEmpty() }
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(text = meta, fontSize = AppFontSize.Caption, color = colors.textSecondary)
                }
            }
            if (signUp.status.isNotEmpty()) {
                StatusBadge(
                    text = signUp.status,
                    bgColor = colors.infoBg,
                    textColor = colors.info
                )
            }
        }
        Spacer(modifier = Modifier.height(AppSpace.Space2))
        GhostButton(
            text = "记入考试安排",
            onClick = onAddToSchedule,
            compact = true
        )
    }
}

private fun formatNumber(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
