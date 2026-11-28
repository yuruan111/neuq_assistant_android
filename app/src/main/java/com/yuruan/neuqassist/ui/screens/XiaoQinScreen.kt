package com.yuruan.neuqassist.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.Keys
import com.yuruan.neuqassist.data.Personalize
import com.yuruan.neuqassist.ui.ChipVariant
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.appSwitchColors
import com.yuruan.neuqassist.ui.components.AppGlassCard
import com.yuruan.neuqassist.ui.components.AppSheetScaffold
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.GlassIconButton
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SegmentedChips
import com.yuruan.neuqassist.ui.components.SettingGroup
import com.yuruan.neuqassist.ui.components.SettingRow
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import kotlin.math.roundToInt

/**
 * 小秦帮页 —— 移植自 HarmonyOS 端 views/XiaoQinView.ets
 *
 * 会话状态卡（登录/刷新）+ 2 列功能宫格 + 设置分组列表 + 个性化半模态中心。
 */

private const val FEEDBACK_MAIL = "yuruan0011@yeah.net"

private data class FeatureItem(
    val icon: Int,
    val title: String,
    val desc: String,
    val url: String = ""
)

private val FEATURES = listOf(
    FeatureItem(
        R.drawable.ic_xq_map,
        "校园地图",
        "校园平面图 · 建筑分布",
        "https://yx.neuq.edu.cn/__local/7/5F/5E/A1E576CD61EE642BCCD9481ABF8_4FA76E63_75EE5.png"
    ),
    FeatureItem(
        R.drawable.ic_xq_calendar,
        "校历与作息",
        "学期日历 · 作息时间",
        "https://jwc.neuq.edu.cn/info/1077/3582.htm"
    ),
    FeatureItem(R.drawable.ic_xq_service, "生活服务", "食堂 · 图书馆 · 班车"),
    FeatureItem(R.drawable.ic_xq_feedback, "意见反馈", "问题反馈 · 功能建议")
)

@Composable
fun XiaoQinScreen(
    sessionModeLabel: String,
    /** 个性化中心读写（主题 / 课表显示 / 默认栏目 / 背景），由宿主传入共享实例 */
    vm: com.yuruan.neuqassist.ui.MainViewModel,
    onWebLogin: () -> Unit,
    onLogout: () -> Unit,
    /** 打开校历 PDF 查看页（由宿主切换全屏路由） */
    onOpenCalendar: () -> Unit = {},
    wallpaperBackdrop: LiquidGlassBackdrop? = null,
    bottomAvoidPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    var showDialog by remember { mutableStateOf<String?>(null) }
    var webUrl by remember { mutableStateOf<String?>(null) }
    var webTitle by remember { mutableStateOf("网页") }
    var showAppearance by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        PageHeader(
            title = "小秦帮",
            subtitle = "校园服务与个性化中心",
            style = PageHeaderStyle.Large,
            trailing = {
                GlassIconButton(
                    onClick = { showAppearance = true },
                    backdrop = wallpaperBackdrop
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_xq_settings),
                        contentDescription = "个性化设置",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpace.Space4),
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space3)
        ) {
            // ===== 会话状态卡 =====
            AppGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)
                ) {
                    val loggedIn = sessionModeLabel != "未登录"
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (loggedIn) colors.success else colors.warning)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sessionModeLabel,
                            fontSize = AppFontSize.Body,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "登录后课表导入与实时查询可用；会话过期时在此刷新",
                            fontSize = AppFontSize.Micro,
                            color = colors.textTertiary
                        )
                    }
                    PrimaryButton(
                        text = if (!loggedIn) "WebVPN登录" else "刷新会话",
                        onClick = onWebLogin,
                        compact = true,
                        fillMaxWidth = false
                    )
                }
            }

            // ===== 功能宫格（2 列） =====
            Column(verticalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                FEATURES.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                        rowItems.forEach { item ->
                            FeatureCard(
                                item = item,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    when (item.title) {
                                        "意见反馈" -> showDialog = "feedback"
                                        "校历与作息" -> onOpenCalendar()
                                        else -> if (item.url.isNotEmpty()) {
                                            webTitle = item.title
                                            webUrl = item.url
                                        }
                                    }
                                }
                            )
                        }
                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // ===== 设置分组列表 =====
            SettingsGroup(
                items = listOf("个性化设置", "隐私政策", "开源许可", "项目地址", "免责声明"),
                onItemClick = { key ->
                    when (key) {
                        "个性化设置" -> showAppearance = true
                        "隐私政策" -> {
                            webTitle = "隐私政策"
                            webUrl = Keys.PRIVACY_POLICY_URL
                        }
                        else -> showDialog = key
                    }
                }
            )

            if (sessionModeLabel != "未登录") {
                GhostButton(
                    text = "退出登录",
                    onClick = onLogout,
                    textColor = colors.danger
                )
            }

            Spacer(modifier = Modifier.height(AppSpace.Space2))

            Text(
                text = com.yuruan.neuqassist.data.BuildInfo.display(),
                fontSize = AppFontSize.Micro,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(AppSpace.Space2 + bottomAvoidPadding))
        }
    }

    // ===== 信息半模态 =====
    when (showDialog) {
        "feedback" -> {
            AppSheetScaffold(
                title = "意见反馈",
                onDismiss = { showDialog = null },
                footer = {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                        GhostButton(
                            text = "复制邮箱",
                            onClick = {
                                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as android.content.ClipboardManager
                                cm.setPrimaryClip(
                                    android.content.ClipData.newPlainText("mail", FEEDBACK_MAIL)
                                )
                                Toast.makeText(context, "已复制反馈邮箱", Toast.LENGTH_SHORT).show()
                                showDialog = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "我知道了",
                            onClick = { showDialog = null },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            ) {
                Text(
                    text = "如遇到问题或有功能建议，欢迎发送邮件至：\n\n$FEEDBACK_MAIL\n\n" +
                        "为避免重复处理，建议在邮件中注明：\n" +
                        "· 设备型号与系统版本\n" +
                        "· 问题现象与复现步骤\n" +
                        "· 如为课表/教室数据异常，请附上相关日期与时段",
                    fontSize = AppFontSize.Body,
                    color = colors.textSecondary
                )
            }
        }
        "开源许可" -> {
            AppSheetScaffold(
                title = "开源许可",
                onDismiss = { showDialog = null },
                footer = {
                    PrimaryButton(text = "我知道了", onClick = { showDialog = null })
                }
            ) {
                Text(
                    text = "本应用参考/移植了以下开源项目，在此感谢所有作者：\n\n" +
                        "1. 时光课程表 shiguangschedule（Apache-2.0）——课表数据结构与网格布局\n" +
                        "github.com/XingHeYuZhuan/shiguangschedule\n\n" +
                        "2. neuq-classroom-app（MIT，本人受邀参与共建）——WebView 注入与本地缓存免登录方案，作者 wanYuea\n" +
                        "github.com/wy723161060/neuq-classroom-app\n\n" +
                        "3. neuq-classroom-query——空教室查询逻辑与数据方案\n" +
                        "github.com/TsiaohanWang/neuq-classroom-query\n\n" +
                        "本项目开源地址：\n${Keys.PROJECT_REPO_URL}\n\n" +
                        "各项目许可证全文见本应用仓库 THIRD-PARTY-NOTICES.md；" +
                        "其余部分为本项目原创代码。",
                    fontSize = AppFontSize.Body,
                    color = colors.textSecondary
                )
            }
        }
        "项目地址" -> {
            AppSheetScaffold(
                title = "项目地址",
                onDismiss = { showDialog = null },
                footer = {
                    Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                        GhostButton(
                            text = "复制地址",
                            onClick = {
                                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                    as android.content.ClipboardManager
                                cm.setPrimaryClip(
                                    android.content.ClipData.newPlainText("repo", Keys.PROJECT_REPO_URL)
                                )
                                Toast.makeText(context, "已复制项目地址", Toast.LENGTH_SHORT).show()
                                showDialog = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "打开仓库",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(Keys.PROJECT_REPO_URL))
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "无法打开浏览器", Toast.LENGTH_SHORT).show()
                                }
                                showDialog = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            ) {
                Text(
                    text = "本项目已在 GitHub 开源，欢迎查看源码、提交 Issue 或反馈建议：\n\n" +
                        Keys.PROJECT_REPO_URL,
                    fontSize = AppFontSize.Body,
                    color = colors.textSecondary
                )
            }
        }
        "免责声明" -> {
            AppSheetScaffold(
                title = "免责声明",
                onDismiss = { showDialog = null },
                footer = {
                    PrimaryButton(text = "我知道了", onClick = { showDialog = null })
                }
            ) {
                Text(
                    text = "1. 本应用为非官方学生工具，与东北大学秦皇岛分校及其教务系统官方无任何隶属或授权关系。\n" +
                        "2. 应用内所有数据来自教务系统公开查询接口，仅供个人学习与参考，不保证完整性、准确性与时效性；" +
                        "课表、教室与节假日信息请以教务系统及学校官方发布为准。\n" +
                        "3. 使用本应用产生的一切后果由使用者自行承担，开发者不对因数据偏差、功能中断或使用不当造成的损失负责。\n" +
                        "4. 账号与密码仅保存在本机（密码经系统加密安全存储），不会上传至任何第三方服务器。\n" +
                        "5. 空教室云端数据来自学校公开接口的公开镜像（neuq.tsiao.io、*.pages.dev），" +
                        "节假日数据来自 timor.tech 公开服务，感谢上述服务的维护者。\n" +
                        "6. 继续使用即表示你已阅读并同意以上内容。",
                    fontSize = AppFontSize.Body,
                    color = colors.textSecondary
                )
            }
        }
        else -> Unit
    }

    // ===== 网页查看（全屏） =====
    val url = webUrl
    if (url != null) {
        WebViewPage(
            url = url,
            title = webTitle,
            onBack = { webUrl = null }
        )
    }

    // ===== 个性化设置 =====
    if (showAppearance) {
        PersonalizeSheet(vm = vm, onDismiss = { showAppearance = false })
    }
}

/** 功能宫格卡片 */
@Composable
private fun FeatureCard(item: FeatureItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    AppGlassCard(
        onClick = onClick,
        modifier = modifier,
        padding = PaddingValues(vertical = AppSpace.Space4, horizontal = AppSpace.Space2)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(AppRadius.Md))
                    .background(primary.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(item.icon),
                    contentDescription = item.title,
                    tint = primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.title,
                fontSize = AppFontSize.Body,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.desc,
                fontSize = AppFontSize.Micro,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 设置分组列表 */
@Composable
private fun SettingsGroup(items: List<String>, onItemClick: (String) -> Unit) {
    val colors = LocalAppColors.current
    AppGlassCard(padding = PaddingValues(horizontal = AppSpace.Space3, vertical = AppSpace.Space1)) {
        items.forEachIndexed { i, item ->
            SettingRow(
                title = item,
                onClick = { onItemClick(item) },
                modifier = Modifier.padding(vertical = AppSpace.Space2)
            )
            if (i < items.size - 1) {
                HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
            }
        }
    }
}

/**
 * 个性化设置中心半模态 —— 5 组 SettingGroup（主题配色 / 课表显示 / 背景与底栏 / 使用习惯 / 关于与重置）
 */
@Composable
private fun PersonalizeSheet(
    vm: com.yuruan.neuqassist.ui.MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    var showResetConfirm by remember { mutableStateOf(false) }

    val pickImageLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val dest = java.io.File(context.filesDir, Personalize.BG_CUSTOM_FILE)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                vm.applyCustomBackground(dest.absolutePath)
                Toast.makeText(context, "已应用自定义背景", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "选择背景失败: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    AppSheetScaffold(
        title = "个性化设置",
        onDismiss = onDismiss,
        footer = {
            PrimaryButton(text = "完成", onClick = onDismiss)
        }
    ) {
        // 1. 主题配色
        SettingGroup(title = "主题配色", useSheetSurface = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                Personalize.THEME_PRESETS.forEach { item ->
                    val selected = vm.themePreset == item.key
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                            .clip(RoundedCornerShape(AppRadius.Md))
                            .background(
                                if (selected) primary.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
                                else Color.Transparent
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) primary else colors.lineSubtle,
                                shape = RoundedCornerShape(AppRadius.Md)
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { vm.updateThemePreset(item.key) }
                            .padding(vertical = AppSpace.Space2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpace.Space1)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(Color(item.argb), CircleShape) // token-exempt: Personalize preset ARGB from data layer
                        )
                        Text(
                            text = item.name,
                            fontSize = AppFontSize.Caption,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HelpText(
                text = "主题色应用于底栏选中态、主要按钮、开关与滑块；" +
                    "正文颜色随浅/深色模式自动保持高对比。"
            )
        }

        // 2. 课表显示
        SettingGroup(title = "课表显示", useSheetSurface = true) {
            SettingRow(title = "卡片风格", subtitle = "柔和浅底或经典饱和色")
            SegmentedChips(
                options = Personalize.CARD_STYLE_OPTIONS.map { it.name },
                selectedIndex = Personalize.CARD_STYLE_OPTIONS.indexOfFirst { it.key == vm.scheduleCardStyle }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleCardStyle(Personalize.CARD_STYLE_OPTIONS[idx].key) },
                variant = ChipVariant.Soft
            )

            SettingRow(title = "课表文字大小", subtitle = "仅课程名、教室等课表内容，不影响布局")
            SegmentedChips(
                options = Personalize.FONT_SCALE_OPTIONS.map { it.name },
                selectedIndex = Personalize.FONT_SCALE_OPTIONS.indexOfFirst { it.key == vm.scheduleFontScale }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleFontScale(Personalize.FONT_SCALE_OPTIONS[idx].key) },
                variant = ChipVariant.Soft
            )

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "课表卡片圆角",
                        fontSize = AppFontSize.Body,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${vm.scheduleCardRadius}dp",
                        fontSize = AppFontSize.Body,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
                Slider(
                    value = vm.scheduleCardRadius.toFloat(),
                    onValueChange = {
                        vm.updateScheduleCardRadius(it.roundToInt(), persist = false)
                    },
                    onValueChangeFinished = { vm.persistScheduleCardRadius() },
                    valueRange = 2f..16f,
                    steps = 13,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = colors.lineStrong
                    )
                )
            }

            SettingRow(title = "节次行高", subtitle = "调高可展示更多课程文字")
            SegmentedChips(
                options = Personalize.ROW_HEIGHT_OPTIONS.map { it.name },
                selectedIndex = Personalize.ROW_HEIGHT_OPTIONS.indexOfFirst { it.key == vm.scheduleRowHeight }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleRowHeight(Personalize.ROW_HEIGHT_OPTIONS[idx].key) },
                variant = ChipVariant.Soft
            )

            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)

            SettingRow(
                title = "周末无课时隐藏周六/周日",
                subtitle = "当周六日无课时按 5 列展示，单列更宽更易读",
                trailing = {
                    Switch(
                        checked = vm.autoHideWeekend,
                        onCheckedChange = { vm.updateAutoHideWeekend(it) },
                        colors = appSwitchColors()
                    )
                }
            )

            SettingRow(
                title = "隐藏课程卡片教师姓名",
                subtitle = "隐藏后课表顶栏显示「看教师」快捷键，一键切换为仅看教师",
                trailing = {
                    Switch(
                        checked = vm.hideCourseTeacher,
                        onCheckedChange = { vm.updateHideCourseTeacher(it) },
                        colors = appSwitchColors()
                    )
                }
            )
        }

        // 3. 背景与底栏
        SettingGroup(title = "背景与底栏", useSheetSurface = true) {
            SettingRow(
                title = "使用背景图片",
                trailing = {
                    Switch(
                        checked = vm.bgEnabled,
                        onCheckedChange = { vm.updateBgEnabled(it) },
                        colors = appSwitchColors()
                    )
                }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(AppSpace.Space2)) {
                GhostButton(
                    text = "从相册选择背景",
                    onClick = { pickImageLauncher.launch("image/*") },
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                if (vm.bgImagePath.isNotEmpty()) {
                    GhostButton(
                        text = "恢复默认",
                        onClick = {
                            vm.resetBackground()
                            Toast.makeText(context, "已恢复内置背景", Toast.LENGTH_SHORT).show()
                        },
                        textColor = colors.danger,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "背景强度（越大越清晰）",
                        fontSize = AppFontSize.Body,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${Math.round(vm.bgDim * 100)}%",
                        fontSize = AppFontSize.Body,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
                Slider(
                    value = vm.bgDim,
                    onValueChange = { vm.updateBgDim(it, persist = false) },
                    onValueChangeFinished = { vm.persistBgDim() },
                    valueRange = 0.6f..1.0f,
                    steps = 19,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = colors.lineStrong
                    )
                )
            }

            SettingRow(
                title = "课表网格线加重",
                subtitle = "背景较花时打开，网格边界更清晰",
                trailing = {
                    Switch(
                        checked = vm.lineWeightSolid,
                        onCheckedChange = { vm.updateLineWeightSolid(it) },
                        colors = appSwitchColors()
                    )
                }
            )
        }

        // 4. 使用习惯
        SettingGroup(title = "使用习惯", useSheetSurface = true) {
            SettingRow(
                title = "音量键切换周次",
                subtitle = "仅课表页且无音频播放/通话时生效，避免影响调音量",
                trailing = {
                    Switch(
                        checked = vm.volumeKeyWeekSwitch,
                        onCheckedChange = { vm.updateVolumeKeyWeekSwitch(it) },
                        colors = appSwitchColors()
                    )
                }
            )

            if (vm.volumeKeyWeekSwitch) {
                SegmentedChips(
                    options = listOf("音量+ 上一周", "音量+ 下一周"),
                    selectedIndex = if (vm.volumeKeyReverse) 1 else 0,
                    onSelect = { idx -> vm.updateVolumeKeyReverse(idx == 1) },
                    variant = ChipVariant.Soft
                )
            }

            HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)

            SettingRow(title = "启动后默认进入", subtitle = "下次冷启动生效")
            SegmentedChips(
                options = Personalize.LAUNCH_TAB_NAMES,
                selectedIndex = vm.defaultLaunchTab.coerceIn(0, Personalize.LAUNCH_TAB_NAMES.lastIndex),
                onSelect = { idx -> vm.updateDefaultLaunchTab(idx) },
                variant = ChipVariant.Soft
            )
            HelpText(text = "仅设置应用冷启动后展示的首个栏目，不影响使用中的页面切换与返回。")
        }

        // 5. 关于与重置
        SettingGroup(title = "关于", useSheetSurface = true) {
            GhostButton(
                text = "恢复默认个性化设置",
                onClick = { showResetConfirm = true },
                textColor = colors.danger
            )
            HelpText(
                text = "提示：自定义背景与背景强度保存在本机；" +
                    "「悬浮底栏透明度」为 HarmonyOS 专有能力，Android 版未提供。"
            )
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.sheetBg,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("恢复默认个性化设置？", fontSize = AppFontSize.Headline, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "将重置：主题配色、课表显示（卡片风格 / 字号 / 行高 / 圆角 / 周末折叠 / 教师显示 / 音量键切周 / 网格线）、默认启动页，" +
                        "以及背景设置（自定义背景会被清除）。\n\n" +
                        "账号密码、登录会话、课程数据、学期起点、缓存与隐私同意状态不受影响。",
                    fontSize = AppFontSize.Body
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    vm.resetPersonalization()
                    Toast.makeText(context, "已恢复默认个性化设置", Toast.LENGTH_SHORT).show()
                }) { Text("恢复默认", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("取消", color = colors.textSecondary)
                }
            }
        )
    }
}
