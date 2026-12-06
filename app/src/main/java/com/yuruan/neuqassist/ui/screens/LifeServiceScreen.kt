package com.yuruan.neuqassist.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.AcademicCalculator
import com.yuruan.neuqassist.data.CourseItem
import com.yuruan.neuqassist.data.CustomExamItem
import com.yuruan.neuqassist.data.ExamScheduleBridge
import com.yuruan.neuqassist.data.ScheduleViewUtil
import com.yuruan.neuqassist.data.UnifiedExamItem
import com.yuruan.neuqassist.ui.AppTextField
import com.yuruan.neuqassist.ui.Chip
import com.yuruan.neuqassist.ui.ChipRow
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LoadingRow
import com.yuruan.neuqassist.ui.MainViewModel
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.AppSheetScaffold
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SegmentedChips
import com.yuruan.neuqassist.ui.components.SettingGroup
import com.yuruan.neuqassist.ui.components.SettingRow
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.CoursePalette
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val EXAM_CATEGORIES = listOf("期末考试", "期中考试", "随堂测验", "实验答辩", "校外等级", "补考", "自定义考试")
private val QUICK_EXAM_TIMES = listOf("09:00-11:00", "14:00-16:00", "19:00-21:00")
private val PREP_NOTE_TAGS = listOf("开卷", "带计算器", "带学生证/身份证", "带2B铅笔与耳机")

/**
 * 小秦帮「生活服务」主页面（v2）：
 * - 成绩查询 / 校外考试 / 考试安排 三合一纯本地学业工具
 * - 首次入学年份引导 + 四重防网关限流减负 + 熔断 60s 倒计时
 * - 考试一键/精调/批量加入课程表 + 自定义考试 + 持久化备注
 */
@Composable
fun LifeServiceScreen(
    vm: MainViewModel,
    onGoWebLogin: () -> Unit,
    onOpenTermStart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val lifecycleOwner = LocalLifecycleOwner.current

    // 页面切后台时优雅暂停同步队列，已落盘数据完整保留
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && vm.academicSyncBusy) {
                vm.pauseAcademicSync("页面切到后台，已暂停同步并保存进度")
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var activeSubTab by rememberSaveable { mutableStateOf(0) } // 0=成绩 1=校外考试 2=考试安排
    var selectedExamSemId by rememberSaveable { mutableStateOf("") }
    var showManageSheet by remember { mutableStateOf(false) }

    // 编辑 / 联动半模态状态
    var scheduleTargetExam by remember { mutableStateOf<UnifiedExamItem?>(null) }
    var batchSheetExams by remember { mutableStateOf<List<UnifiedExamItem>?>(null) }
    var batchSheetTitle by remember { mutableStateOf("") }
    var editingCustomExam by remember { mutableStateOf<CustomExamItem?>(null) }
    var editingEamsNoteTarget by remember { mutableStateOf<UnifiedExamItem?>(null) }

    // 从视图层弹出的短期提示同步转为系统 Toast
    LaunchedEffect(vm.academicSyncSuccessMsg) {
        if (vm.academicSyncSuccessMsg.isNotEmpty()) {
            Toast.makeText(context, vm.academicSyncSuccessMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val (nowYear, nowMonth) = remember { AcademicCalculator.currentYearAndMonth() }
    val filteredSems = remember(vm.academicData.semesters, vm.enrollmentYear) {
        AcademicCalculator.filterSemestersByEnrollment(
            vm.academicData.semesters,
            vm.enrollmentYear,
            nowYear,
            nowMonth
        )
    }
    LaunchedEffect(filteredSems) {
        if (selectedExamSemId.isEmpty() || filteredSems.none { it.id == selectedExamSemId }) {
            val firstId = filteredSems.firstOrNull()?.id
                ?: vm.academicData.examTerms.firstOrNull()?.semesterId
                ?: ""
            if (firstId.isNotEmpty()) selectedExamSemId = firstId
        }
    }

    val earliestGradeYear = remember(vm.academicData.grades) {
        AcademicCalculator.earliestGradeStartYear(vm.academicData.grades)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom))
    ) {
        PageHeader(
            title = "生活服务",
            subtitle = if (vm.enrollmentYear in 2005..2030) {
                "${vm.enrollmentYear}级 · 数据仅保存于本机"
            } else {
                "成绩 · 考试 · 纯本地存储"
            },
            style = PageHeaderStyle.Compact,
            onBack = onBack,
            trailing = {
                if (vm.enrollmentYear in 2005..2030) {
                    IconButton(
                        onClick = { vm.startAcademicLightweightSync() },
                        enabled = !vm.academicSyncBusy
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "轻量同步学业数据",
                            tint = if (vm.academicSyncBusy) colors.textTertiary else primary
                        )
                    }
                    IconButton(onClick = { showManageSheet = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_xq_settings),
                            contentDescription = "学业管理与隐私",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpace.Space4, vertical = AppSpace.Space3),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
        ) {
            if (vm.enrollmentYear !in 2005..2030) {
                EnrollmentYearOnboarding(
                    nowYear = nowYear,
                    suggestedYear = AcademicCalculator.suggestEnrollmentYear(
                        vm.username,
                        vm.academicData.grades,
                        nowYear
                    ),
                    onConfirm = { year ->
                        vm.saveEnrollmentYear(year)
                        Toast.makeText(context, "已设定为 ${year} 级", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                // 同步进度 / 冷却 / 分段 / 过期 / 年份交叉校验横幅
                if (vm.academicSyncBusy) {
                    AppGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                LoadingRow(text = vm.academicSyncStatus.ifEmpty { "正在同步教务学业数据…" })
                            }
                            GhostButton(
                                text = "取消",
                                onClick = { vm.pauseAcademicSync() },
                                compact = true,
                                fillMaxWidth = false,
                                textColor = colors.danger
                            )
                        }
                    }
                }

                if (vm.academicCooldownLeft > 0) {
                    StatusBanner(
                        kind = StatusKind.Danger,
                        text = "触发教务访问保护，熔断冷却中（剩余 ${vm.academicCooldownLeft}s，期间禁止重试请求）"
                    )
                }

                vm.academicSegmentPause?.let { pauseInfo ->
                    StatusBanner(
                        kind = StatusKind.Warning,
                        text = "WebVPN 低频分段暂停：本段已请求 ${pauseInfo.requestsDone} 次，剩余 ${pauseInfo.remainingSemesters} 个历史学期（下一学期：${pauseInfo.nextSemesterName}）。",
                        actionLabel = "继续下一段",
                        onAction = { vm.startAcademicHistoryBackfill() },
                        extraContent = {
                            Text(
                                text = "暂不继续（已拉取学期已封存）",
                                fontSize = AppFontSize.Caption,
                                color = colors.textSecondary,
                                modifier = Modifier.clickable { vm.dismissAcademicSegmentPause() }
                            )
                        }
                    )
                }

                if (vm.academicSessionExpired || vm.sessionCookies.isEmpty()) {
                    StatusBanner(
                        kind = StatusKind.Info,
                        text = if (vm.sessionCookies.isEmpty()) {
                            "当前未登录教务，可先查看已缓存记录或新增自定义考试；登录后可同步成绩与考试"
                        } else {
                            vm.academicSyncError.ifEmpty { "教务会话已过期，请前往网页登录刷新会话（已保存进度不丢失）" }
                        },
                        actionLabel = "去网页登录",
                        onAction = onGoWebLogin
                    )
                } else if (vm.academicSyncError.isNotEmpty() && vm.academicCooldownLeft <= 0) {
                    StatusBanner(
                        kind = StatusKind.Danger,
                        text = vm.academicSyncError
                    )
                }

                if (earliestGradeYear in 2005..2030 && earliestGradeYear < vm.enrollmentYear) {
                    StatusBanner(
                        kind = StatusKind.Info,
                        text = "检测到成绩最早来自 ${earliestGradeYear} 学年，早于当前设定的 ${vm.enrollmentYear} 级。",
                        actionLabel = "修正为 ${earliestGradeYear}级",
                        onAction = {
                            vm.saveEnrollmentYear(earliestGradeYear)
                            Toast.makeText(context, "已修正为 ${earliestGradeYear} 级", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                SegmentedChips(
                    options = listOf("成绩查询", "校外考试", "考试安排"),
                    selectedIndex = activeSubTab.coerceIn(0, 2),
                    onSelect = { activeSubTab = it },
                    variant = ChipVariant.Soft
                )

                when (activeSubTab) {
                    0 -> LifeServiceGradesView(
                        data = vm.academicData,
                        enrollmentYear = vm.enrollmentYear,
                        onRequestSync = { vm.startAcademicLightweightSync() }
                    )
                    1 -> LifeServiceOtherExamsView(
                        data = vm.academicData,
                        onRequestSync = { vm.startAcademicLightweightSync() },
                        onRecordToExamSchedule = { subj, sem, date, remark ->
                            editingCustomExam = CustomExamItem(
                                id = "",
                                name = subj,
                                category = "校外等级",
                                semesterLabel = sem.ifEmpty { AcademicCalculator.inferSemesterLabelFromDate(date) },
                                examDate = date,
                                examTime = "09:00-11:00",
                                note = remark
                            )
                        }
                    )
                    else -> LifeServiceExamsView(
                        data = vm.academicData,
                        enrollmentYear = vm.enrollmentYear,
                        termStartDate = vm.termStartDate,
                        timeSlots = vm.timeSlots,
                        scheduleCourses = vm.scheduleCourses,
                        syncBusy = vm.academicSyncBusy,
                        selectedSemesterId = selectedExamSemId,
                        onSelectSemester = { selectedExamSemId = it },
                        onFetchSemester = { semId -> vm.fetchAcademicSemesterExams(semId) },
                        onFetchBatch = { semId, batchId -> vm.fetchAcademicSingleBatch(semId, batchId) },
                        onAddCustomExam = { defSem ->
                            editingCustomExam = CustomExamItem(
                                id = "",
                                name = "",
                                category = "期末考试",
                                semesterLabel = defSem,
                                examDate = todayDateKey(),
                                examTime = "09:00-11:00"
                            )
                        },
                        onEditCustomExam = { cid ->
                            vm.academicData.customExams.firstOrNull { it.id == cid }?.let {
                                editingCustomExam = it
                            }
                        },
                        onEditEamsNote = { ex -> editingEamsNoteTarget = ex },
                        onOpenScheduleSheet = { ex -> scheduleTargetExam = ex },
                        onOpenBatchScheduleSheet = { list, semTitle ->
                            batchSheetExams = list
                            batchSheetTitle = semTitle
                        },
                        onBatchSyncUpdates = { courses ->
                            vm.batchUpsertExamCourses(courses)
                            Toast.makeText(context, "已批量更新 ${courses.size} 场考试到课表", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpace.Space4))
        }
    }

    // ===== 1. 管理与隐私面板 =====
    if (showManageSheet) {
        AcademicManageSheet(
            vm = vm,
            nowYear = nowYear,
            onDismiss = { showManageSheet = false }
        )
    }

    // ===== 2. 单场精调加入/更新/移出课表 =====
    scheduleTargetExam?.let { exam ->
        ExamToScheduleSheet(
            exam = exam,
            vm = vm,
            onOpenTermStart = {
                scheduleTargetExam = null
                onOpenTermStart()
            },
            onDismiss = { scheduleTargetExam = null }
        )
    }

    // ===== 3. 本学期批量加入课表 =====
    batchSheetExams?.let { list ->
        BatchAddExamsSheet(
            exams = list,
            semesterTitle = batchSheetTitle,
            vm = vm,
            onOpenTermStart = {
                batchSheetExams = null
                onOpenTermStart()
            },
            onDismiss = { batchSheetExams = null }
        )
    }

    // ===== 4. 自定义考试新增/编辑 =====
    editingCustomExam?.let { draft ->
        CustomExamEditorSheet(
            initial = draft,
            vm = vm,
            onDismiss = { editingCustomExam = null },
            onSavedAndAskSchedule = { savedItem ->
                editingCustomExam = null
                // 切到考试安排视图方便继续操作
                activeSubTab = 2
                Toast.makeText(context, "已保存自定义考试「${savedItem.name}」", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // ===== 5. 教务考试自由备注 =====
    editingEamsNoteTarget?.let { target ->
        ExamNoteEditorSheet(
            exam = target,
            onSave = { newNote ->
                vm.saveEamsExamNote(target.noteKey, newNote)
                editingEamsNoteTarget = null
                Toast.makeText(context, "已保存备注（若已入课表可一键同步更新）", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { editingEamsNoteTarget = null }
        )
    }

    // ===== 6. 换号防串号保护弹窗 =====
    if (vm.academicAccountMismatchTag.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { vm.dismissAcademicAccountMismatch() },
            containerColor = colors.sheetBg,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("检测到教务账号变更", fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "当前登录的教务账号与本机已保存的学业数据指纹不一致。\n\n" +
                        "为防止不同账号成绩与考试记录混杂，切换账号将清空原账号从教务拉取的成绩/考试快照（自定义考试保留）。是否切换为新账号？",
                    fontSize = AppFontSize.Body
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmAcademicAccountSwitch() }) {
                    Text("确认切换", color = primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissAcademicAccountMismatch() }) {
                    Text("取消", color = colors.textSecondary)
                }
            }
        )
    }
}

/** 首次进入：入学年份引导页 */
@Composable
private fun EnrollmentYearOnboarding(
    nowYear: Int,
    suggestedYear: Int,
    onConfirm: (Int) -> Unit
) {
    val colors = LocalAppColors.current
    val quickYears = remember(nowYear) { (nowYear downTo (nowYear - 5)).toList() }
    var customInput by remember {
        mutableStateOf(if (suggestedYear in 2005..2030) suggestedYear.toString() else nowYear.toString())
    }
    var selectedQuick by remember {
        mutableStateOf(
            if (suggestedYear in quickYears) suggestedYear else nowYear
        )
    }

    AppGlassCard {
        Text(
            text = "设置入学年份以开启生活服务",
            fontSize = AppFontSize.Headline,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(AppSpace.Space2))
        StatusBanner(
            kind = StatusKind.Info,
            text = "隐私与限流说明：所有成绩与考试数据仅保存在本机设备（已禁止云备份与外部上传）。设置入学年份可精准限定查询范围，避免全量扫库触发教务系统限流。"
        )
        Spacer(modifier = Modifier.height(AppSpace.Space3))
        Text(
            text = "快捷选择近期届别",
            fontSize = AppFontSize.Caption,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(AppSpace.Space2))
        val labels = quickYears.map { y ->
            if (y == suggestedYear) "${y}级 (推荐)" else "${y}级"
        }
        ChipRow(
            items = labels,
            selectedIndex = quickYears.indexOf(selectedQuick),
            onSelect = { idx ->
                val y = quickYears[idx]
                selectedQuick = y
                customInput = y.toString()
            },
            wrap = true,
            variant = ChipVariant.Soft
        )
        Spacer(modifier = Modifier.height(AppSpace.Space3))
        Text(
            text = "或输入自定义入学年份（2005 ~ 2030，兼容五年制/延毕/研究生）",
            fontSize = AppFontSize.Caption,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(AppSpace.Space1))
        AppTextField(
            value = customInput,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(4)
                customInput = digits
                val parsed = digits.toIntOrNull()
                if (parsed in quickYears) selectedQuick = parsed!! else selectedQuick = -1
            },
            placeholder = "例如：2024"
        )
        Spacer(modifier = Modifier.height(AppSpace.Space4))
        val parsedYear = customInput.toIntOrNull()
        val valid = parsedYear != null && parsedYear in 2005..2030
        PrimaryButton(
            text = if (valid) "确认设为 ${parsedYear} 级" else "请输入 2005~2030 之间年份",
            enabled = valid,
            onClick = {
                if (parsedYear != null && parsedYear in 2005..2030) {
                    onConfirm(parsedYear)
                }
            }
        )
    }
}

/** 管理、补齐历年考试与隐私清除半模态 */
@Composable
private fun AcademicManageSheet(
    vm: MainViewModel,
    nowYear: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    var yearInput by remember(vm.enrollmentYear) { mutableStateOf(vm.enrollmentYear.toString()) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var alsoRemoveSchedule by remember { mutableStateOf(true) }

    AppSheetScaffold(
        title = "学业数据管理与隐私",
        onDismiss = onDismiss,
        footer = { PrimaryButton(text = "完成", onClick = onDismiss) }
    ) {
        SettingGroup(title = "入学年份设置", useSheetSurface = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AppTextField(
                        value = yearInput,
                        onValueChange = { yearInput = it.filter { c -> c.isDigit() }.take(4) },
                        placeholder = "2005~2030"
                    )
                }
                val parsed = yearInput.toIntOrNull()
                PrimaryButton(
                    text = "更新",
                    enabled = parsed != null && parsed in 2005..2030 && parsed != vm.enrollmentYear,
                    compact = true,
                    fillMaxWidth = false,
                    onClick = {
                        if (parsed != null && parsed in 2005..2030) {
                            vm.saveEnrollmentYear(parsed)
                            Toast.makeText(context, "已更新为 ${parsed} 级", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
            HelpText("仅拉取该入学年份至当前学期的历史数据（最多 6 学年），当前参考年份：${nowYear}。")
        }

        SettingGroup(title = "同步与缓存状态", useSheetSurface = true) {
            SettingRow(
                title = "轻量刷新（成绩 + 校外考试 + 本学期）",
                subtitle = "约 3~4 次请求，防高频屏蔽",
                onClick = {
                    onDismiss()
                    vm.startAcademicLightweightSync()
                }
            )
            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
            SettingRow(
                title = "低频补齐历年考试安排",
                subtitle = "仅补齐未封存历史学期，WebVPN 每 12 次自动暂停分段",
                onClick = {
                    onDismiss()
                    vm.startAcademicHistoryBackfill()
                }
            )
            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
            val data = vm.academicData
            HelpText(
                text = "成绩缓存：${formatStamp(data.gradesUpdatedAt)}（${data.grades.size} 条）\n" +
                    "校外考试：${formatStamp(data.otherExamsUpdatedAt)}（${data.otherExamGrades.size} 成绩 / ${data.otherExamSignUps.size} 报名）\n" +
                    "已封存学期：${data.examTerms.count { it.sealed }} / ${data.semesters.size}，自定义考试 ${data.customExams.size} 场"
            )
        }

        SettingGroup(title = "纯本地隐私与数据清除", useSheetSurface = true) {
            HelpText("数据仅保存于应用私有沙箱 academic_local.json，已禁止系统云备份与换机传输，日志不打印任何成绩/学号明细。")
            GhostButton(
                text = "清除全部本地学业数据",
                onClick = { showClearConfirm = true },
                textColor = colors.danger
            )
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.sheetBg,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("清除全部本地学业数据？", fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                    Text(
                        "将物理删除本机存储的全部成绩、校外考试、考试安排缓存、自定义考试与自由备注。",
                        fontSize = AppFontSize.Body
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { alsoRemoveSchedule = !alsoRemoveSchedule },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = alsoRemoveSchedule,
                            onCheckedChange = { alsoRemoveSchedule = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Text("同时从课表中移除由考试添加的日程", fontSize = AppFontSize.Caption, color = colors.textPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onDismiss()
                    vm.clearAllAcademicData(alsoRemoveSchedule)
                }) { Text("确认清除", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("取消", color = colors.textSecondary)
                }
            }
        )
    }
}

/** 单场考试精调加入/更新/移出课表半模态 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamToScheduleSheet(
    exam: UnifiedExamItem,
    vm: MainViewModel,
    onOpenTermStart: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val draft = remember(exam, vm.termStartDate, vm.timeSlots, vm.scheduleCourses) {
        ExamScheduleBridge.computeScheduleDraft(exam, vm.termStartDate, vm.timeSlots, vm.scheduleCourses)
    }
    val alreadyAdded = remember(exam.id, vm.scheduleCourses) {
        vm.scheduleCourses.any { it.id == exam.id }
    }

    var name by remember(draft) { mutableStateOf(draft.course.name) }
    var week by remember(draft) { mutableStateOf(draft.course.weeks.firstOrNull() ?: 1) }
    var day by remember(draft) { mutableStateOf(draft.course.day) }
    var startSec by remember(draft) { mutableStateOf(draft.course.startSection) }
    var endSec by remember(draft) { mutableStateOf(draft.course.endSection) }
    var position by remember(draft) { mutableStateOf(draft.course.position) }
    var colorIdx by remember(draft) { mutableStateOf(draft.course.colorIndex) }
    var remark by remember(draft) { mutableStateOf(draft.course.remark) }

    val liveCourse = remember(name, week, day, startSec, endSec, position, colorIdx, remark, exam) {
        CourseItem(
            id = exam.id,
            name = name.trim().ifEmpty { draft.course.name },
            teacher = exam.category,
            position = position.trim(),
            day = day,
            startSection = startSec,
            endSection = maxOf(startSec, endSec),
            colorIndex = colorIdx,
            weeks = listOf(week.coerceIn(1, ScheduleViewUtil.MAX_WEEK)),
            remark = remark.trim()
        )
    }
    val liveConflicts = remember(liveCourse, vm.scheduleCourses) {
        ExamScheduleBridge.detectConflicts(liveCourse, vm.scheduleCourses)
    }

    AppSheetScaffold(
        title = if (alreadyAdded) "调整 / 更新课表考试" else "添加到课程表",
        subtitle = "确定性防重复写入，可直接微调周次、节次与地点",
        onDismiss = onDismiss,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                if (alreadyAdded) {
                    GhostButton(
                        text = "移出课表",
                        onClick = {
                            vm.removeExamCourseFromSchedule(exam.id)
                            Toast.makeText(context, "已从课表移出", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        textColor = colors.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = if (alreadyAdded) "保存并更新课表" else "确认加入课表",
                    onClick = {
                        vm.upsertExamCourseToSchedule(liveCourse)
                        Toast.makeText(context, "已同步到第 $week 周课表", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        if (draft.outOfRange) {
            StatusBanner(
                kind = StatusKind.Warning,
                text = "按当前学期起点推算为第 ${draft.rawWeek} 周（超出课表 1~20 周范围）。请先校准学期起点，或手动调整下方目标周次后再写入。",
                actionLabel = "去校准学期起点",
                onAction = onOpenTermStart
            )
        } else if (!draft.hasValidDate) {
            StatusBanner(
                kind = StatusKind.Warning,
                text = "当前考试日期尚未公布，请手动选择目标周次与星期。"
            )
        }

        if (liveConflicts.isNotEmpty()) {
            StatusBanner(
                kind = StatusKind.Info,
                text = "同周同天时段与「${liveConflicts.joinToString("、")}」存在重叠（课表网格将按副列并排显示）"
            )
        }

        AppTextField(value = name, onValueChange = { name = it }, placeholder = "课表显示名称")
        AppTextField(value = position, onValueChange = { position = it }, placeholder = "考场地点与座位")

        Text(text = "目标周次：第 $week 周", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GhostButton(
                text = "上一周",
                onClick = { if (week > 1) week-- },
                compact = true,
                modifier = Modifier.weight(1f)
            )
            GhostButton(
                text = "本周(${vm.realWeek})",
                onClick = { week = vm.realWeek.coerceIn(1, 20) },
                compact = true,
                modifier = Modifier.weight(1f)
            )
            GhostButton(
                text = "下一周",
                onClick = { if (week < 20) week++ },
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text(text = "星期", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        val weekDays = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
        ChipRow(
            items = weekDays,
            selectedIndex = (day - 1).coerceIn(0, 6),
            onSelect = { day = it + 1 },
            variant = ChipVariant.Soft
        )

        Text(
            text = "起止节次（共 ${vm.timeSlots.size} 节）：第$startSec - 第$endSec 节",
            fontSize = AppFontSize.Caption,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
            GhostButton(
                text = "起始 +1/-1",
                onClick = {
                    val next = if (startSec < vm.timeSlots.size) startSec + 1 else 1
                    startSec = next
                    if (endSec < next) endSec = next
                },
                compact = true,
                modifier = Modifier.weight(1f)
            )
            GhostButton(
                text = "结束 +1/-1",
                onClick = {
                    endSec = if (endSec < vm.timeSlots.size) endSec + 1 else startSec
                },
                compact = true,
                modifier = Modifier.weight(1f)
            )
        }

        Text(text = "卡片颜色", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
            CoursePalette.forEachIndexed { idx, col ->
                val selected = colorIdx == idx
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(col)
                        .then(
                            if (selected) Modifier.border(2.dp, colors.textPrimary, CircleShape)
                            else Modifier
                        )
                        .clickable { colorIdx = idx }
                )
            }
        }

        AppTextField(
            value = remark,
            onValueChange = { remark = it },
            placeholder = "写入课表详情页的备注信息",
            singleLine = false
        )
    }
}

/** 本学期批量加入课表勾选半模态 */
@Composable
private fun BatchAddExamsSheet(
    exams: List<UnifiedExamItem>,
    semesterTitle: String,
    vm: MainViewModel,
    onOpenTermStart: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val drafts = remember(exams, vm.termStartDate, vm.timeSlots, vm.scheduleCourses) {
        exams.map { ex ->
            ex to ExamScheduleBridge.computeScheduleDraft(ex, vm.termStartDate, vm.timeSlots, vm.scheduleCourses)
        }
    }
    var checkedIds by remember(drafts) {
        mutableStateOf(
            drafts.filter { (_, d) -> d.hasValidDate && !d.outOfRange }.map { (ex, _) -> ex.id }.toSet()
        )
    }
    val hasOutOfRange = remember(drafts) { drafts.any { (_, d) -> d.outOfRange } }

    AppSheetScaffold(
        title = "批量加入课程表",
        subtitle = semesterTitle.ifEmpty { "当前选中学期" },
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(
                text = "写入已选 ${checkedIds.size} 场考试",
                enabled = checkedIds.isNotEmpty(),
                onClick = {
                    val chosen = drafts.filter { (ex, _) -> ex.id in checkedIds }.map { (_, d) -> d.course }
                    vm.batchUpsertExamCourses(chosen)
                    Toast.makeText(context, "已批量写入 ${chosen.size} 场考试到课表", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            )
        }
    ) {
        if (hasOutOfRange) {
            StatusBanner(
                kind = StatusKind.Warning,
                text = "部分考试按当前学期起点推算超出 1~20 周范围（已自动取消勾选，避免错塞），可先校准学期起点。",
                actionLabel = "校准学期起点",
                onAction = onOpenTermStart
            )
        }

        drafts.forEach { (exam, draft) ->
            val checked = exam.id in checkedIds
            val shape = RoundedCornerShape(AppRadius.Sm)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surfaceSubtle, shape)
                    .border(BorderStroke(1.dp, colors.lineSubtle), shape)
                    .clickable {
                        checkedIds = if (checked) checkedIds - exam.id else checkedIds + exam.id
                    }
                    .padding(AppSpace.Space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { isChk ->
                        checkedIds = if (isChk) checkedIds + exam.id else checkedIds - exam.id
                    },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = exam.name,
                        fontSize = AppFontSize.Body,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val desc = buildString {
                        if (!draft.hasValidDate) {
                            append("日期待定（暂按第1周）")
                        } else if (draft.outOfRange) {
                            append("第${draft.rawWeek}周（越界，默认按第${draft.course.weeks.first()}周）")
                        } else {
                            append("第${draft.rawWeek}周 周${listOf("一", "二", "三", "四", "五", "六", "日")[draft.course.day - 1]} 第${draft.course.startSection}-${draft.course.endSection}节")
                        }
                        append(" · ${draft.course.position}")
                    }
                    Text(text = desc, fontSize = AppFontSize.Micro, color = colors.textSecondary)
                    if (draft.conflicts.isNotEmpty()) {
                        Text(
                            text = "与 ${draft.conflicts.joinToString("、")} 时段冲突（将副列并排）",
                            fontSize = AppFontSize.Micro,
                            color = colors.warning
                        )
                    }
                }
            }
        }
    }
}

/** 自定义考试新增/编辑/删除半模态 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomExamEditorSheet(
    initial: CustomExamItem,
    vm: MainViewModel,
    onDismiss: () -> Unit,
    onSavedAndAskSchedule: (CustomExamItem) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val isEdit = initial.id.isNotEmpty()
    val inSchedule = isEdit && vm.scheduleCourses.any { it.id == ExamScheduleBridge.examCourseIdForCustom(initial.id) }

    var name by remember(initial) { mutableStateOf(initial.name) }
    var category by remember(initial) { mutableStateOf(initial.category.ifEmpty { "期末考试" }) }
    var examDate by remember(initial) { mutableStateOf(initial.examDate.ifEmpty { todayDateKey() }) }
    var examTime by remember(initial) { mutableStateOf(initial.examTime.ifEmpty { "09:00-11:00" }) }
    var room by remember(initial) { mutableStateOf(initial.room) }
    var seat by remember(initial) { mutableStateOf(initial.seat) }
    var note by remember(initial) { mutableStateOf(initial.note) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deleteFromSchedule by remember { mutableStateOf(true) }

    val autoSemester = remember(examDate, initial.semesterLabel) {
        AcademicCalculator.inferSemesterLabelFromDate(examDate).ifEmpty { initial.semesterLabel }
    }

    AppSheetScaffold(
        title = if (isEdit) "编辑自定义考试" else "新增自定义考试",
        subtitle = if (autoSemester.isNotEmpty()) "归属学期：$autoSemester" else "",
        onDismiss = onDismiss,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                if (isEdit) {
                    GhostButton(
                        text = "删除",
                        onClick = { showDeleteConfirm = true },
                        textColor = colors.danger,
                        modifier = Modifier.weight(1f)
                    )
                }
                PrimaryButton(
                    text = "保存",
                    enabled = name.isNotBlank(),
                    onClick = {
                        val item = initial.copy(
                            id = initial.id.ifBlank { "c_${System.currentTimeMillis()}" },
                            name = name.trim(),
                            category = category.trim().ifEmpty { "自定义考试" },
                            semesterLabel = autoSemester,
                            examDate = examDate.trim(),
                            examTime = examTime.trim(),
                            room = room.trim(),
                            seat = seat.trim(),
                            note = note.trim()
                        )
                        vm.saveCustomExam(item)
                        onSavedAndAskSchedule(item)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        AppTextField(value = name, onValueChange = { name = it }, placeholder = "考试名称（必填，如 大学英语六级）")

        Text(text = "考试类别", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            EXAM_CATEGORIES.forEach { cat ->
                Chip(
                    item = cat,
                    selected = category == cat,
                    onClick = { category = cat },
                    variant = ChipVariant.Soft
                )
            }
        }
        AppTextField(value = category, onValueChange = { category = it }, placeholder = "自定义类别名称")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                AppTextField(value = examDate, onValueChange = { examDate = it }, placeholder = "日期 YYYY-MM-DD")
            }
            GhostButton(
                text = "选择日期",
                compact = true,
                fillMaxWidth = false,
                onClick = {
                    val cal = parseDateCalendar(examDate)
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            examDate = "$y-${(m + 1).toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }
            )
        }

        Text(text = "常用考试时段", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        ChipRow(
            items = QUICK_EXAM_TIMES,
            selectedIndex = QUICK_EXAM_TIMES.indexOf(examTime),
            onSelect = { idx -> examTime = QUICK_EXAM_TIMES[idx] },
            wrap = true,
            variant = ChipVariant.Soft
        )
        AppTextField(value = examTime, onValueChange = { examTime = it }, placeholder = "考试时间（如 09:00-11:00）")

        Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
            Box(modifier = Modifier.weight(1f)) {
                AppTextField(value = room, onValueChange = { room = it }, placeholder = "考场地点（选填）")
            }
            Box(modifier = Modifier.width(110.dp)) {
                AppTextField(value = seat, onValueChange = { seat = it }, placeholder = "座位号")
            }
        }

        Text(text = "快捷备考标签", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            PREP_NOTE_TAGS.forEach { tag ->
                Chip(
                    item = "+ $tag",
                    selected = note.contains(tag),
                    onClick = { note = appendPrepTag(note, tag) },
                    variant = ChipVariant.Soft
                )
            }
        }
        AppTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = "自由备注（仅保存本机，同步到课表可查看）",
            singleLine = false
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.sheetBg,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("删除自定义考试？", fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                    Text("确认删除「${initial.name}」吗？", fontSize = AppFontSize.Body)
                    if (inSchedule) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteFromSchedule = !deleteFromSchedule },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = deleteFromSchedule,
                                onCheckedChange = { deleteFromSchedule = it },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text("同时从课表中移除该考试日程", fontSize = AppFontSize.Caption, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.deleteCustomExam(initial.id, alsoRemoveFromSchedule = inSchedule && deleteFromSchedule)
                    Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }) { Text("删除", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消", color = colors.textSecondary)
                }
            }
        )
    }
}

/** 教务考试自由备注编辑半模态（稳定主键持久化，教务同步永不覆盖） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamNoteEditorSheet(
    exam: UnifiedExamItem,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember(exam) { mutableStateOf(exam.userNote) }

    AppSheetScaffold(
        title = "考试备注",
        subtitle = exam.name,
        onDismiss = onDismiss,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                GhostButton(
                    text = "清空",
                    onClick = { onSave("") },
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "保存备注",
                    onClick = { onSave(note) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    ) {
        HelpText("教务备注使用稳定主键独立存储于本机，即使教务后续补充考场或调整日期，你的备注也不会丢失。")
        Text(text = "快捷备考标签", fontSize = AppFontSize.Caption, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)
        ) {
            PREP_NOTE_TAGS.forEach { tag ->
                Chip(
                    item = "+ $tag",
                    selected = note.contains(tag),
                    onClick = { note = appendPrepTag(note, tag) },
                    variant = ChipVariant.Soft
                )
            }
        }
        AppTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = "输入备考提醒、考点重点等",
            singleLine = false
        )
    }
}

private fun appendPrepTag(current: String, tag: String): String {
    val cur = current.trim()
    if (cur.contains(tag)) return cur
    return if (cur.isEmpty()) tag else "$cur；$tag"
}

private fun todayDateKey(): String {
    val cal = Calendar.getInstance()
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

private fun parseDateCalendar(dateStr: String): Calendar {
    val cal = Calendar.getInstance()
    val parts = dateStr.trim().split("-")
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
            cal.set(y, m - 1, d)
        }
    }
    return cal
}

private fun formatStamp(ts: Long): String {
    if (ts <= 0L) return "未同步"
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ts))
}
