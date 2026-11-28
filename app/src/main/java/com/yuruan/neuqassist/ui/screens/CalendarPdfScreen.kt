package com.yuruan.neuqassist.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuruan.neuqassist.data.CalendarPdf
import com.yuruan.neuqassist.net.HttpService
import com.yuruan.neuqassist.ui.PrimaryButton
import com.yuruan.neuqassist.ui.components.PageHeader
import com.yuruan.neuqassist.ui.components.PageHeaderStyle
import com.yuruan.neuqassist.ui.components.StatusBanner
import com.yuruan.neuqassist.ui.components.StatusKind
import com.yuruan.neuqassist.ui.theme.AppFontSize
import com.yuruan.neuqassist.ui.theme.AppSpace
import com.yuruan.neuqassist.ui.theme.LocalAppColors

/**
 * 校历查看页 —— 对应 HarmonyOS 端 WebViewPage.ets 的 calendarMode。
 *
 * 下载 PDF → PdfRenderer 逐页渲染为图片 → 竖向滚动查看 + 页码导航。
 */
@Composable
fun CalendarPdfScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalAppColors.current
    val primary = MaterialTheme.colorScheme.primary
    var state by remember { mutableStateOf("loading") }   // loading|ready|error
    var errorMsg by remember { mutableStateOf("") }
    var pageCount by remember { mutableStateOf(0) }
    var currentPage by remember { mutableStateOf(0) }
    var pageBmp by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(false) }

    // 首次进入：下载 PDF
    LaunchedEffect(Unit) {
        val pdf = CalendarPdf.ensurePdf(context, HttpService())
        if (pdf == null) {
            errorMsg = "校历 PDF 下载失败，请检查网络后点「重试」。"
            state = "error"
        } else {
            pageCount = CalendarPdf.pageCount(context)
            if (pageCount <= 0) {
                errorMsg = "校历文件无法打开（可能已失效，请等待教务处发布新校历）。"
                state = "error"
            } else {
                currentPage = 0
                state = "ready"
            }
        }
    }

    // 渲染当前页
    LaunchedEffect(state, currentPage) {
        if (state == "ready") {
            rendering = true
            val metrics = context.resources.displayMetrics
            val bmp = CalendarPdf.renderPage(context, currentPage, metrics.widthPixels)
            pageBmp = bmp
            rendering = false
        }
    }

    Column(modifier = modifier.fillMaxSize().background(colors.pageFallback)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.sheetBg)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        ) {
            PageHeader(
                title = "2026-2027 学年校历",
                style = PageHeaderStyle.Compact,
                onBack = onBack,
                trailing = {
                    TextButton(onClick = {
                        CalendarPdf.clearCache(context)
                        state = "loading"
                    }) {
                        Text(
                            text = "重新下载",
                            fontSize = AppFontSize.Caption,
                            fontWeight = FontWeight.SemiBold,
                            color = primary
                        )
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
        ) {
            when (state) {
                "loading" -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = primary)
                        Spacer(modifier = Modifier.height(AppSpace.Space3))
                        Text(
                            "正在下载校历…",
                            fontSize = AppFontSize.Caption,
                            color = colors.textSecondary
                        )
                    }
                }

                "error" -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = AppSpace.Space4),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpace.Space4)
                    ) {
                        StatusBanner(kind = StatusKind.Danger, text = errorMsg)
                        PrimaryButton(
                            text = "重试",
                            onClick = {
                                state = "loading"
                                errorMsg = ""
                            },
                            fillMaxWidth = false
                        )
                    }
                }

                "ready" -> Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceCard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AppSpace.Space4, vertical = AppSpace.Space2),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "‹ 上一页",
                                fontSize = AppFontSize.Body,
                                fontWeight = FontWeight.Medium,
                                color = if (currentPage > 0) primary else colors.textTertiary,
                                modifier = Modifier
                                    .clickable(enabled = currentPage > 0) { currentPage-- }
                                    .padding(horizontal = AppSpace.Space3, vertical = AppSpace.Space1)
                            )
                            Text(
                                text = "第 ${currentPage + 1} / $pageCount 页",
                                fontSize = AppFontSize.Caption,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = AppSpace.Space3)
                            )
                            Text(
                                text = "下一页 ›",
                                fontSize = AppFontSize.Body,
                                fontWeight = FontWeight.Medium,
                                color = if (currentPage < pageCount - 1) primary else colors.textTertiary,
                                modifier = Modifier
                                    .clickable(enabled = currentPage < pageCount - 1) { currentPage++ }
                                    .padding(horizontal = AppSpace.Space3, vertical = AppSpace.Space1)
                            )
                        }
                        HorizontalDivider(color = colors.lineSubtle, thickness = 1.dp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(Color.White), // token-exempt: PDF paper background
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val bmp = pageBmp
                        if (rendering || bmp == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = primary)
                            }
                        } else {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "校历第 ${currentPage + 1} 页",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                contentScale = ContentScale.FillWidth
                            )
                        }
                    }
                }
            }
        }
    }
}
