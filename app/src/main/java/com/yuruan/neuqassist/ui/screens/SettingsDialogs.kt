package com.yuruan.neuqassist.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.data.TermInfo
import com.yuruan.neuqassist.data.TimeSlot
import com.yuruan.neuqassist.ui.AppTextField
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LoadingRow
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.appSwitchColors
import com.yuruan.neuqassist.ui.components.AppSheetScaffold
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.SettingGroup
import com.yuruan.neuqassist.ui.components.SettingRow
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppLineHeight
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors

/**
 * 空教室查询页的高级设置半模态 —— 移植自 HarmonyOS 端 Index.ets 的 settingsPanel
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassroomSettingsDialog(
    username: String,
    password: String,
    useWebvpn: Boolean,
    authType: String,
    webvpnUsername: String,
    webvpnPassword: String,
    serverUrl: String,
    onUsername: (String) -> Unit,
    onPassword: (String) -> Unit,
    onUseWebvpn: (Boolean) -> Unit,
    onAuthType: (String) -> Unit,
    onWebvpnUsername: (String) -> Unit,
    onWebvpnPassword: (String) -> Unit,
    onServerUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    AppSheetScaffold(
        title = "高级设置",
        subtitle = "网页通道优先，直连与自建接口仅按需回退",
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(text = "完成", onClick = onDismiss)
        }
    ) {
        HelpText(
            text = "默认使用「网页通道」：在「小秦帮 → 教务登录」登录一次即可，无需账号密码。" +
                "下方为可选的直连方式配置（网页通道失败时自动回退）。"
        )

        SettingGroup(title = "自建云端服务器（可选）", useSheetSurface = true) {
            HelpText(
                text = "配置后云端查询优先从你的服务器获取（部署见 server/server.py）。留空则直接访问公共镜像。"
            )
            AppTextField(serverUrl, onServerUrl, "自建服务器接口（可选）")
        }

        SettingGroup(title = "教务系统账号（可选）", useSheetSurface = true) {
            AppTextField(username, onUsername, "学号")
            AppTextField(password, onPassword, "密码", isPassword = true)
            SettingRow(
                title = "校外访问（WebVPN）",
                trailing = {
                    Switch(
                        checked = useWebvpn,
                        onCheckedChange = onUseWebvpn,
                        colors = appSwitchColors()
                    )
                }
            )

            if (useWebvpn) {
                HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
                Text(
                    text = "WebVPN 账号（留空则使用上方学号）",
                    fontSize = AppFontSize.Caption,
                    color = colors.textSecondary
                )
                AppTextField(webvpnUsername, onWebvpnUsername, "WebVPN/统一身份认证账号")
                AppTextField(webvpnPassword, onWebvpnPassword, "WebVPN/统一身份认证密码", isPassword = true)

                Text(
                    text = "认证方式",
                    fontSize = AppFontSize.Caption,
                    color = colors.textSecondary
                )
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                ) {
                    val radioColors = RadioButtonDefaults.colors(
                        selectedColor = primary,
                        unselectedColor = colors.textSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onAuthType("cas") }
                    ) {
                        RadioButton(
                            selected = authType == "cas",
                            onClick = { onAuthType("cas") },
                            colors = radioColors
                        )
                        Text("统一身份认证", fontSize = AppFontSize.Caption, color = colors.textPrimary)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onAuthType("local") }
                    ) {
                        RadioButton(
                            selected = authType == "local",
                            onClick = { onAuthType("local") },
                            colors = radioColors
                        )
                        Text("本地账号", fontSize = AppFontSize.Caption, color = colors.textPrimary)
                    }
                }
                HelpText(
                    text = "提示：校外网络（含流量）直连教务系统会被 HTTP 483 拒绝，需开启 WebVPN。" +
                        "账号密码仅保存在本机加密存储中。"
                )
            }
        }
    }
}

/**
 * 学期起点设置半模态 —— 移植自 HarmonyOS 端 ScheduleView.ets 的 TermStartEditor
 */
@Composable
fun TermStartDialog(
    currentKey: String,
    onPickDate: () -> Unit,
    onOpenCalendar: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    AppSheetScaffold(
        title = "学期起点",
        subtitle = "当前开学日期（第 1 周的周一）",
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(text = "完成", onClick = onDismiss)
        }
    ) {
        SettingGroup(useSheetSurface = true) {
            Text(
                text = "当前第 1 周周一",
                fontSize = AppFontSize.Caption,
                color = colors.textTertiary
            )
            Text(
                text = currentKey,
                fontSize = AppFontSize.Title,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            HelpText(text = "打开教务处校历页面，可在线查看开学日期。")
        }

        PrimaryButton(text = "查看校历", onClick = onOpenCalendar)
        GhostButton(text = "手动选择日期", onClick = onPickDate)

        HelpText(
            text = "手动选择会取所选日期所在周的周一为第 1 周起点。" +
                "周次对不准时在此修正，学期起点也是导入时自动选学期的依据。"
        )
    }
}

/**
 * 上课时间编辑半模态 —— 移植自 HarmonyOS 端 ScheduleView.ets 的 TimeSlotsEditor
 */
@Composable
fun TimeSlotsDialog(
    slots: List<TimeSlot>,
    onSlotChange: (Int, TimeSlot) -> Unit,
    onAddSlot: () -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    var wheelIndex by remember { mutableStateOf(-1) }
    var wheelIsStart by remember { mutableStateOf(true) }

    AppSheetScaffold(
        title = "上课时间",
        subtitle = "点击时间弹出滚轮选择（24 小时制）",
        onDismiss = onDismiss,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                GhostButton(text = "取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                PrimaryButton(text = "保存", onClick = onSave, modifier = Modifier.weight(1f))
            }
        }
    ) {
        val rowShape = RoundedCornerShape(AppRadius.Sm)
        slots.forEachIndexed { i, slot ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(colors.surfaceCard, rowShape)
                    .border(BorderStroke(1.dp, colors.lineSubtle), rowShape)
                    .padding(horizontal = AppSpace.Space3, vertical = AppSpace.Space2),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
            ) {
                Text(
                    text = "第${i + 1}节",
                    fontSize = AppFontSize.Caption,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TimeChip(
                    text = slot.startTime,
                    onClick = { wheelIndex = i; wheelIsStart = true }
                )
                Text("~", fontSize = AppFontSize.Caption, color = colors.textSecondary)
                TimeChip(
                    text = slot.endTime,
                    onClick = { wheelIndex = i; wheelIsStart = false }
                )
                IconButton(
                    onClick = { onRemoveSlot(i) },
                    enabled = slots.size > 1,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "删除节次",
                        tint = if (slots.size > 1) colors.textSecondary else colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        GhostButton(
            text = "+ 添加节次",
            onClick = onAddSlot,
            enabled = slots.size < 15
        )
        HelpText(text = "注意：重新导入课表会重置为教务下发的作息。至少保留一节。")
    }

    // 保留轻量化 AlertDialog 时间滚轮，避免半模态叠加导致焦点抢占
    if (wheelIndex >= 0 && wheelIndex < slots.size) {
        val idx = wheelIndex
        val isStart = wheelIsStart
        val current = if (isStart) slots[idx].startTime else slots[idx].endTime
        TimeWheelDialog(
            current = current,
            onCancel = { wheelIndex = -1 },
            onConfirm = { value ->
                val old = slots[idx]
                val next = if (isStart) {
                    old.copy(startTime = value)
                } else {
                    old.copy(endTime = value)
                }
                onSlotChange(idx, next)
                wheelIndex = -1
            }
        )
    }
}

/** 小时轮 0-23 */
private val WHEEL_HOURS = (0..23).map { String.format("%02d", it) }

/** 分钟轮 5 分钟一档（12 档） */
private val WHEEL_MINUTES = (0..11).map { String.format("%02d", it * 5) }

/** 可点击的时间胶囊 */
@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AppRadius.Xs)
    Box(
        modifier = Modifier
            .height(34.dp)
            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
            .clip(shape)
            .background(colors.surfaceSubtle, shape)
            .border(BorderStroke(1.dp, colors.lineStrong), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = AppSpace.Space3),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, fontSize = AppFontSize.Caption, color = colors.textPrimary)
    }
}

/**
 * 时间滚轮（适配深/浅色 sheetBg）
 */
@Composable
private fun TimeWheelDialog(
    current: String,
    onCancel: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    val parts = current.split(":")
    var hourIdx by remember {
        mutableStateOf(
            parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
        )
    }
    var minIdx by remember {
        mutableStateOf(
            ((parts.getOrNull(1)?.toIntOrNull() ?: 0) / 5).coerceIn(0, 11)
        )
    }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = colors.sheetBg,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        title = { Text("选择时间", fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${WHEEL_HOURS[hourIdx]}:${WHEEL_MINUTES[minIdx]}",
                    fontSize = AppFontSize.Display,
                    fontWeight = FontWeight.Bold,
                    color = primary,
                    modifier = Modifier.padding(vertical = AppSpace.Space2)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space4)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("时", fontSize = AppFontSize.Caption, color = colors.textSecondary)
                        LazyColumn(
                            modifier = Modifier.height(150.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(WHEEL_HOURS) { i, h ->
                                val selected = i == hourIdx
                                Text(
                                    text = h,
                                    fontSize = if (selected) AppFontSize.Headline else AppFontSize.Body,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) primary else colors.textSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { hourIdx = i }
                                        .padding(vertical = AppSpace.Space2, horizontal = AppSpace.Space5)
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("分（5 分钟一档）", fontSize = AppFontSize.Caption, color = colors.textSecondary)
                        LazyColumn(
                            modifier = Modifier.height(150.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(WHEEL_MINUTES) { i, m ->
                                val selected = i == minIdx
                                Text(
                                    text = m,
                                    fontSize = if (selected) AppFontSize.Headline else AppFontSize.Body,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) primary else colors.textSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { minIdx = i }
                                        .padding(vertical = AppSpace.Space2, horizontal = AppSpace.Space5)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm("${WHEEL_HOURS[hourIdx]}:${WHEEL_MINUTES[minIdx]}") }) {
                Text("确定", color = primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("取消", color = colors.textSecondary)
            }
        }
    )
}

/**
 * 导入课表半模态 —— 移植自 HarmonyOS 端 ScheduleView.ets 的 ImportView
 */
@Composable
fun ImportScheduleDialog(
    sessionReady: Boolean,
    busy: Boolean,
    statusText: String,
    errorText: String,
    terms: List<TermInfo>,
    onStartWebImport: () -> Unit,
    onWebLogin: () -> Unit,
    onPickTerm: (String) -> Unit,
    onPickFile: () -> Unit,
    onReload: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    AppSheetScaffold(
        title = "导入课表",
        subtitle = "在教务页面同源上下文中直接读取课表",
        onDismiss = onDismiss,
        footer = {
            GhostButton(text = "关闭", onClick = onDismiss)
        }
    ) {
        HelpText(
            text = "无需输入账号密码，复用「小秦帮 → 教务/WebVPN 登录」会话。导入会覆盖当前课表与作息时间。"
        )
        if (errorText.isNotEmpty()) {
            StatusBanner(kind = StatusKind.Danger, text = errorText)
        }

        SettingGroup(title = "方式一：网页通道自动导入", useSheetSurface = true) {
            if (busy) {
                LoadingRow(text = statusText.ifEmpty { "处理中…" })
            } else {
                if (terms.isEmpty()) {
                    PrimaryButton(text = "启动网页通道", onClick = onStartWebImport)
                    if (!sessionReady) {
                        HelpText(text = "尚未登录：请先完成网页登录（校外默认走 WebVPN，可在页内一键切换直连）。")
                    }
                } else {
                    Text(
                        text = statusText.ifEmpty { "请选择要导入的学期：" },
                        fontSize = AppFontSize.Caption,
                        color = colors.textSecondary
                    )
                    terms.forEach { t ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val termShape = RoundedCornerShape(AppRadius.Sm)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                                .clip(termShape)
                                .background(colors.surfaceSubtle, termShape)
                                .border(BorderStroke(1.dp, colors.lineSubtle), termShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onPickTerm(t.id) }
                                .padding(horizontal = AppSpace.Space3, vertical = AppSpace.Space2),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = t.name,
                                fontSize = AppFontSize.Body,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "导入",
                                fontSize = AppFontSize.Caption,
                                fontWeight = FontWeight.SemiBold,
                                color = primary
                            )
                        }
                    }
                    GhostButton(text = "重新检测", onClick = onReload, compact = true)
                }

                if (!sessionReady || errorText.contains("过期") || errorText.contains("登录")) {
                    GhostButton(text = "去网页登录（WebVPN / 教务）", onClick = onWebLogin)
                } else {
                    GhostButton(text = "切换 / 重新网页登录", onClick = onWebLogin, compact = true)
                }
            }
        }

        SettingGroup(title = "方式二：从导出文件导入（免登录）", useSheetSurface = true) {
            HelpText(
                text = "在任意浏览器登录教务 → 课表页右上角「导出」，把文件发送到手机后在此选择。"
            )
            GhostButton(text = "从导出文件导入", onClick = onPickFile)
        }
    }
}

/** FAQ 单条问答卡片 */
@Composable
private fun FaqSection(head: String, body: String) {
    val colors = LocalAppColors.current
    SettingGroup(useSheetSurface = true) {
        Text(
            text = head,
            fontSize = AppFontSize.Body,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary
        )
        Text(
            text = body,
            fontSize = AppFontSize.Caption,
            color = colors.textSecondary,
            lineHeight = AppLineHeight.Caption
        )
    }
}

/**
 * 常见问题（FAQ）半模态 —— 移植自 HarmonyOS 端 ScheduleView.ets 的 FaqView
 */
@Composable
fun FaqDialog(onDismiss: () -> Unit) {
    AppSheetScaffold(
        title = "课表使用说明",
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(text = "我知道了", onClick = onDismiss)
        }
    ) {
        FaqSection(
            "📥 导入课表",
            "① 先到「小秦帮」页完成教务登录（导入复用该会话，无需二次输密码）。\n" +
                "② 课表右上角调整面板 →「导入课表」。若提示未登录，点「去网页登录」，完成后回来点「登录完成，重新检测」。\n" +
                "③ 学期列表出现后会按学期起点自动选中当前学期，也可手动点某学期的「导入」。\n" +
                "④ 免登录备选：在任意浏览器登录教务 → 课表页右上角「导出」，把文件发送到手机，在导入面板点「从导出文件导入」。\n" +
                "注意：导入会覆盖现有课表与自定义作息时间。"
        )
        FaqSection(
            "📚 手动添加课程",
            "调整面板 →「课程管理」→「+ 添加课程」：填课程名称（必填），教师、地点选填，选星期、起止节次和颜色，保存后立即显示在课表上。\n" +
                "列表中点编辑或删除图标即可修改与移除。"
        )
        FaqSection(
            "🗓 周次怎么选 / 单次课",
            "新课程默认全学期（第1-20周）都有。可用快捷预设一键套用：全学期 / 单周 / 双周 / 前半 / 后半；也可点周数字自由勾选任意组合（如第3、5、8周）。\n" +
                "单次课：点「单次」预设会自动选中本周（考试、补课、讲座提醒），仅该周显示。"
        )
        FaqSection(
            "⏰ 上课时间不对",
            "每节课的起止时间在 调整面板 →「上课时间」中修改，保存后课表按新作息显示。\n" +
                "注意：重新导入课表会重置为教务下发的作息。"
        )
        FaqSection(
            "🔢 周次对不准怎么办",
            "若顶部「第X周」与实际不符，是学期起点不对：调整面板 →「学期起点」→ 选开学第一周的周一日期。\n" +
                "学期起点也是导入时自动选学期的依据。"
        )
        FaqSection(
            "🔄 切换周次",
            "课表区域左右滑动切换上一周 / 下一周，也可点顶部的左右箭头按钮。\n" +
                "查看其他周时，点击「回到本周」按钮或双击空白处返回当前周。"
        )
        FaqSection(
            "💾 数据保存在哪",
            "课表、作息、学期起点、手动添加的课程都保存在手机本地，打开应用自动恢复；卸载应用会清空。\n" +
                "换机或卸载前建议截图备份，重新登录教务即可再次导入。"
        )
        FaqSection(
            "📮 遇到问题",
            "在小秦帮页点「意见反馈」获取反馈邮箱。反馈时请附截图并说明操作步骤，更容易定位问题。"
        )
    }
}
