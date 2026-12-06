package com.yuruan.neuqassist.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.R
import com.yuruan.neuqassist.data.Keys
import com.yuruan.neuqassist.data.Personalize
import com.yuruan.neuqassist.ui.HelpText
import com.yuruan.neuqassist.ui.LiquidGlassBackdrop
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.appSwitchColors
import com.yuruan.neuqassist.ui.components.AppSheetScaffold
import com.yuruan.neuqassist.ui.components.AppleSegmentedControl
import com.yuruan.neuqassist.ui.components.CollapsingGlassTopBar
import com.yuruan.neuqassist.ui.components.GhostButton
import com.yuruan.neuqassist.ui.components.GlassIconButton
import com.yuruan.neuqassist.ui.components.LiveStatusDot
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.SettingGroup
import com.yuruan.neuqassist.ui.components.SettingRow
import com.yuruan.neuqassist.ui.components.UnifiedPanel
import com.yuruan.neuqassist.ui.glassPressBounce
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppLineHeight
import com.yuruan.neuqassist.ui.theme.AppMotion
import com.yuruan.neuqassist.ui.theme.AppRadius
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.AppTracking
import com.yuruan.neuqassist.ui.theme.LocalAppColors
import com.yuruan.neuqassist.ui.theme.LocalWallpaperActive
import kotlin.math.roundToInt

/**
 * 小秦帮页 —— Apple Liquid Glass 重构
 *
 *  - 顶部大标题 + 滑块按钮，滚动收起为 CollapsingGlassTopBar；
 *  - 全页唯一彩色渐变液态玻璃主卡（Hero Session Card + 光斑 + 毛玻璃胶囊按钮）；
 *  - 校园服务合并为统一发丝线面板（20dp 灰度线性图标 + 箭头）；
 *  - 设置与关于改为纯文字发丝线列表（去除多余图标）；
 *  - 退出登录使用独立克制红字面板。
 */

private const val FEEDBACK_MAIL = "yuruan0011@yeah.net"

private data class FeatureItem(
    val icon: Int,
    val title: String,
    val desc: String,
    val url: String = ""
)

private val SERVICES = listOf(
    FeatureItem(R.drawable.ic_xq_service, "生活服务", "成绩查询 · 考试安排 · 校园服务"),
    FeatureItem(
        R.drawable.ic_xq_calendar,
        "校历与作息",
        "学期教学日历 · 东秦作息时间",
        "https://jwc.neuq.edu.cn/info/1077/3582.htm"
    ),
    FeatureItem(
        R.drawable.ic_xq_map,
        "校园地图",
        "本部与南校区平面图 · 建筑分布",
        "https://yx.neuq.edu.cn/__local/7/5F/5E/A1E576CD61EE642BCCD9481ABF8_4FA76E63_75EE5.png"
    ),
    FeatureItem(R.drawable.ic_xq_feedback, "意见反馈", "问题反馈 · 功能建议")
)

@Composable
fun XiaoQinScreen(
    sessionModeLabel: String,
    /** 个性化中心读写（主题 / 课表显示 / 默认栏目 / 背景），由宿主传入共享实例 */
    vm: com.yuruan.neuqassist.ui.MainViewModel,
    onWebLogin: () -> Unit,
    onSwitchLoginMode: () -> Unit = onWebLogin,
    onLogout: () -> Unit,
    /** 打开校历 PDF 查看页（由宿主切换全屏路由） */
    onOpenCalendar: () -> Unit = {},
    /** 打开「生活服务」全屏学业页（由宿主切换全屏路由） */
    onOpenLifeService: () -> Unit = {},
    wallpaperBackdrop: LiquidGlassBackdrop? = null,
    bottomAvoidPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val scrollState = rememberScrollState()
    val thresholdPx = with(LocalDensity.current) { 44.dp.toPx() }
    val showCompactTopBar by remember { derivedStateOf { scrollState.value > thresholdPx } }

    var showDialog by remember { mutableStateOf<String?>(null) }
    var webUrl by remember { mutableStateOf<String?>(null) }
    var webTitle by remember { mutableStateOf("网页") }
    var showAppearance by remember { mutableStateOf(false) }

    val themeName = remember(vm.themePreset) {
        Personalize.THEME_PRESETS.firstOrNull { it.key == vm.themePreset }?.name ?: "默认蓝"
    }
    val cardStyleName = remember(vm.scheduleCardStyle) {
        Personalize.CARD_STYLE_OPTIONS.firstOrNull { it.key == vm.scheduleCardStyle }?.name ?: "柔和"
    }
    val personalizeSummary = "$themeName · $cardStyleName"

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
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
                            painter = painterResource(R.drawable.ic_xq_sliders),
                            contentDescription = "个性化设置",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpace.Space4),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                // ===== 唯一彩色液态玻璃主卡（Hero Session Card） =====
                HeroSessionCard(
                    sessionModeLabel = sessionModeLabel,
                    sessionMode = vm.sessionMode,
                    onPrimaryClick = onWebLogin,
                    onSwitchModeClick = onSwitchLoginMode
                )

                // ===== 校园服务列表（20dp 灰度线性图标 + 标题/副标题 + 右箭头） =====
                GroupHeader("校园服务")
                UnifiedPanel {
                    SERVICES.forEachIndexed { idx, item ->
                        SettingRow(
                            title = item.title,
                            subtitle = item.desc,
                            onClick = {
                                when (item.title) {
                                    "生活服务" -> onOpenLifeService()
                                    "校历与作息" -> onOpenCalendar()
                                    "意见反馈" -> showDialog = "feedback"
                                    else -> if (item.url.isNotEmpty()) {
                                        webTitle = item.title
                                        webUrl = item.url
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(item.icon),
                                    contentDescription = item.title,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = 10.dp)
                        )
                        if (idx < SERVICES.lastIndex) {
                            HorizontalDivider(color = colors.hairline, thickness = 1.dp)
                        }
                    }
                }

                // ===== 设置与关于（纯文字紧凑行，无多余图标） =====
                GroupHeader("设置与关于")
                val settingsItems = listOf("个性化设置", "隐私政策", "开源许可", "项目地址", "免责声明")
                UnifiedPanel {
                    settingsItems.forEachIndexed { idx, key ->
                        SettingRow(
                            title = key,
                            valueText = if (key == "个性化设置") personalizeSummary else "",
                            compact = true,
                            onClick = {
                                when (key) {
                                    "个性化设置" -> showAppearance = true
                                    "隐私政策" -> {
                                        webTitle = "隐私政策"
                                        webUrl = Keys.PRIVACY_POLICY_URL
                                    }
                                    else -> showDialog = key
                                }
                            },
                            modifier = Modifier.padding(horizontal = AppSpace.Space4, vertical = 12.dp)
                        )
                        if (idx < settingsItems.lastIndex) {
                            HorizontalDivider(color = colors.hairline, thickness = 1.dp)
                        }
                    }
                }

                // ===== 克制退出登录操作面板 =====
                if (sessionModeLabel != "未登录") {
                    UnifiedPanel {
                        val logoutInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .glassPressBounce(logoutInteraction, pressedScale = AppMotion.PressScale)
                                .clickable(
                                    interactionSource = logoutInteraction,
                                    indication = null,
                                    onClick = onLogout
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "退出登录",
                                fontSize = AppFontSize.Body,
                                fontWeight = FontWeight.Medium,
                                color = colors.danger
                            )
                        }
                    }
                }

                Text(
                    text = com.yuruan.neuqassist.data.BuildInfo.display(),
                    fontSize = AppFontSize.Caption,
                    fontWeight = if (wpActive) FontWeight.Medium else FontWeight.Normal,
                    style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
                    color = if (wpActive) colors.wpChromeTextLabel else colors.textQuaternary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = AppSpace.Space4 + bottomAvoidPadding),
                    textAlign = TextAlign.Center
                )
            }
        }

        CollapsingGlassTopBar(
            title = "小秦帮",
            visible = showCompactTopBar,
            backdrop = wallpaperBackdrop,
            modifier = Modifier.align(Alignment.TopCenter)
        )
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

@Composable
private fun GroupHeader(title: String) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    Text(
        text = title,
        fontSize = AppFontSize.Caption,
        fontWeight = FontWeight.SemiBold,
        color = if (wpActive) colors.wpChromeTextLabel else colors.textTertiary,
        modifier = Modifier.padding(start = 6.dp, bottom = 0.dp)
    )
}

/** 全页唯一渐变液态玻璃主卡（渐变底色 + 双径向光斑 + 毛玻璃胶囊按钮） */
@Composable
private fun HeroSessionCard(
    sessionModeLabel: String,
    sessionMode: String,
    onPrimaryClick: () -> Unit,
    onSwitchModeClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val wpActive = LocalWallpaperActive.current
    val primary = MaterialTheme.colorScheme.primary
    val loggedIn = sessionModeLabel != "未登录"
    val eyebrow = when {
        !loggedIn -> "未连接 · 教务会话"
        sessionMode == "eams" -> "校内直连 · 会话已连接"
        else -> "WEBVPN · 会话已连接"
    }
    val heroShape = RoundedCornerShape(AppRadius.Hero)
    val gradBrush = Brush.linearGradient(
        colors = listOf(primary, colors.heroGradEnd),
        start = Offset.Zero,
        end = Offset(900f, 650f)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (wpActive) 18.dp else 16.dp,
                shape = heroShape,
                clip = false,
                ambientColor = primary.copy(alpha = if (wpActive) 0.26f else 0.24f),
                spotColor = primary.copy(alpha = if (wpActive) 0.26f else 0.24f)
            )
            .clip(heroShape)
            .background(gradBrush)
            .then(
                if (wpActive) {
                    Modifier.border(0.8.dp, colors.textOnAccent.copy(alpha = 0.32f), heroShape)
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.heroOrbLight, Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = 120.dp.toPx()
                ),
                radius = 120.dp.toPx(),
                center = Offset(size.width * 0.92f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.heroOrbAccent, Color.Transparent),
                    center = Offset(size.width * 0.28f, size.height * 1.1f),
                    radius = 100.dp.toPx()
                ),
                radius = 100.dp.toPx(),
                center = Offset(size.width * 0.28f, size.height * 1.1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                LiveStatusDot(active = loggedIn, warning = !loggedIn)
                Text(
                    text = eyebrow,
                    fontSize = AppFontSize.Micro,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textOnAccent.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (loggedIn) "教务会话就绪" else "登录教务系统",
                fontSize = AppFontSize.Title,
                fontWeight = FontWeight.Bold,
                letterSpacing = AppTracking.Title,
                color = colors.textOnAccent
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (loggedIn) {
                    "课表导入、实时空教室与成绩查询均可直接使用，过期时可一键刷新。"
                } else {
                    "完成一次统一身份认证或校内教务登录后，即可解锁实时空教室与成绩同步。"
                },
                fontSize = AppFontSize.Caption,
                color = colors.textOnAccent.copy(alpha = 0.82f)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val mainInteraction = remember { MutableInteractionSource() }
                val subInteraction = remember { MutableInteractionSource() }
                val chipShape = RoundedCornerShape(AppRadius.Full)
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .glassPressBounce(mainInteraction, pressedScale = 0.95f)
                        .clip(chipShape)
                        .background(colors.textOnAccent.copy(alpha = 0.18f), chipShape)
                        .border(1.dp, colors.textOnAccent.copy(alpha = 0.26f), chipShape)
                        .clickable(
                            interactionSource = mainInteraction,
                            indication = null,
                            onClick = onPrimaryClick
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = colors.textOnAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (loggedIn) "刷新会话" else "WebVPN 登录",
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textOnAccent,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .glassPressBounce(subInteraction, pressedScale = 0.95f)
                        .clip(chipShape)
                        .background(colors.textOnAccent.copy(alpha = 0.10f), chipShape)
                        .border(1.dp, colors.textOnAccent.copy(alpha = 0.16f), chipShape)
                        .clickable(
                            interactionSource = subInteraction,
                            indication = null,
                            onClick = onSwitchModeClick
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "切换登录方式",
                        fontSize = AppFontSize.Caption,
                        fontWeight = FontWeight.Medium,
                        color = colors.textOnAccent.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }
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
        SettingGroup(title = "主题强调色", useSheetSurface = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Personalize.THEME_PRESETS.forEach { item ->
                    val selected = vm.themePreset == item.key
                    val interactionSource = remember { MutableInteractionSource() }
                    val swatchShape = RoundedCornerShape(AppRadius.Sm)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .glassPressBounce(interactionSource, pressedScale = AppMotion.PressScale)
                            .clip(swatchShape)
                            .background(if (selected) colors.surfaceCard else colors.pageFallback, swatchShape)
                            .then(
                                if (selected) {
                                    Modifier.border(1.5.dp, primary, swatchShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { vm.updateThemePreset(item.key) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(Color(item.argb), CircleShape) // token-exempt: Personalize preset ARGB from data layer
                        )
                        Text(
                            text = item.name,
                            fontSize = AppFontSize.Caption,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
            SettingRow(title = "课表卡片风格", subtitle = "柔和浅底或经典饱和色", showArrow = false)
            AppleSegmentedControl(
                options = Personalize.CARD_STYLE_OPTIONS.map { it.name },
                selectedIndex = Personalize.CARD_STYLE_OPTIONS.indexOfFirst { it.key == vm.scheduleCardStyle }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleCardStyle(Personalize.CARD_STYLE_OPTIONS[idx].key) },
                compact = true
            )

            SettingRow(title = "课表文字大小", subtitle = "仅课程名、教室等课表内容，不影响布局", showArrow = false)
            AppleSegmentedControl(
                options = Personalize.FONT_SCALE_OPTIONS.map { it.name },
                selectedIndex = Personalize.FONT_SCALE_OPTIONS.indexOfFirst { it.key == vm.scheduleFontScale }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleFontScale(Personalize.FONT_SCALE_OPTIONS[idx].key) },
                compact = true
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
                        style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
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
                        inactiveTrackColor = colors.trackMuted
                    )
                )
            }

            SettingRow(title = "节次行高", subtitle = "调高可展示更多课程文字", showArrow = false)
            AppleSegmentedControl(
                options = Personalize.ROW_HEIGHT_OPTIONS.map { it.name },
                selectedIndex = Personalize.ROW_HEIGHT_OPTIONS.indexOfFirst { it.key == vm.scheduleRowHeight }
                    .coerceAtLeast(0),
                onSelect = { idx -> vm.updateScheduleRowHeight(Personalize.ROW_HEIGHT_OPTIONS[idx].key) },
                compact = true
            )

            HorizontalDivider(color = colors.hairline, thickness = 1.dp)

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

        // 3. 背景与壁纸兼容（仅在「经典实色」风格下生效；柔和态显示一键切换引导并无损保留原壁纸配置）
        val isSolidCardStyle = vm.scheduleCardStyle == Personalize.CARD_STYLE_SOLID
        SettingGroup(title = "背景与壁纸兼容", useSheetSurface = true) {
            if (!isSolidCardStyle) {
                val guideShape = RoundedCornerShape(AppRadius.Md)
                val quickBtnShape = RoundedCornerShape(AppRadius.Full)
                val quickInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(guideShape)
                        .background(colors.pageFallback, guideShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "自定义壁纸与半透明轻玻璃面板仅在「经典实色」风格下生效，切回柔和模式将无损保留原壁纸配置。",
                        fontSize = AppFontSize.Caption,
                        lineHeight = AppLineHeight.Caption,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .glassPressBounce(quickInteraction, pressedScale = 0.95f)
                            .clip(quickBtnShape)
                            .background(primary, quickBtnShape)
                            .clickable(
                                interactionSource = quickInteraction,
                                indication = null
                            ) {
                                vm.switchToSolidWithWallpaper()
                                Toast.makeText(context, "已切换至经典实色并启用壁纸兼容", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "切至经典实色",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textOnAccent,
                            maxLines = 1
                        )
                    }
                }
            } else {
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

                if (vm.bgEnabled) {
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
                                text = "背景保护强度",
                                fontSize = AppFontSize.Body,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${Math.round(vm.bgDim * 100)}%",
                                fontSize = AppFontSize.Body,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = AppTracking.TABULAR_NUMS),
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
                                inactiveTrackColor = colors.trackMuted
                            )
                        )
                    }
                }
            }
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
                AppleSegmentedControl(
                    options = listOf("音量+ 上一周", "音量+ 下一周"),
                    selectedIndex = if (vm.volumeKeyReverse) 1 else 0,
                    onSelect = { idx -> vm.updateVolumeKeyReverse(idx == 1) },
                    compact = true
                )
            }

            HorizontalDivider(color = colors.hairline, thickness = 1.dp)

            SettingRow(title = "启动后默认进入", subtitle = "下次冷启动生效", showArrow = false)
            AppleSegmentedControl(
                options = Personalize.LAUNCH_TAB_NAMES,
                selectedIndex = vm.defaultLaunchTab.coerceIn(0, Personalize.LAUNCH_TAB_NAMES.lastIndex),
                onSelect = { idx -> vm.updateDefaultLaunchTab(idx) },
                compact = true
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
