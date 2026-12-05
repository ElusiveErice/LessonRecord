package com.ark.lessonrecord.ui.screens.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.ui.theme.HomeAccent
import com.ark.lessonrecord.ui.theme.PaymentAccent
import com.ark.lessonrecord.ui.theme.isDarkScheme
import com.ark.lessonrecord.utils.formatAmount
import com.ark.lessonrecord.utils.formatLessonNumber
import kotlin.math.roundToInt

/**
 * 统计数据页
 * 范围可切换（本月 / 近 3 月 / 近 6 月 / 全部），概览与榜单跟随范围；
 * 走势图固定看近 6 个月，方便观察趋势
 */
@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    viewModel: StatisticsViewModel = getStatisticsVm()
) {
    val state by viewModel.uiState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val students by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teachers by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())
    var showFilterSheet by remember { mutableStateOf(false) }

    // 两个系列的固定色：上课沿用主页灰蓝，缴费沿用缴费页墨绿
    val dark = MaterialTheme.colorScheme.isDarkScheme()
    val lessonColor = if (dark) Color(0xFF9FBECC) else HomeAccent
    val payColor = if (dark) Color(0xFF7ED9B0) else PaymentAccent

    // 筛选摘要：期间 +（可选）学生 +（可选）教师
    val filterSummary = buildString {
        append(filter.periodLabel())
        filter.studentId?.let { id ->
            append(" · ")
            append(students.firstOrNull { it.id == id }?.name ?: "指定学生")
        }
        filter.teacherId?.let { id ->
            append(" · 教师 ")
            append(teachers.firstOrNull { it.id == id }?.name ?: "指定教师")
        }
    }

    if (showFilterSheet) {
        RangeFilterSheet(
            filter = filter,
            students = students,
            teachers = teachers,
            showStudent = true,
            showTeacher = true,
            onDismiss = { showFilterSheet = false },
            onConfirm = { viewModel.setFilter(it) }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "统计数据", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ====================== 筛选条 ======================
            FilterBar(
                text = filterSummary,
                active = filter.isActive,
                onOpen = { showFilterSheet = true },
                onClear = { viewModel.clearFilter() },
                // 外层 Column 已经有 12dp 边距，这里不再叠加
                horizontalPadding = 0.dp
            )

            // ====================== 概览 ======================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OverviewCard(
                        label = "上课课时",
                        value = formatLessonNumber(state.lessonHours),
                        unit = "课时 ｜ ${state.lessonTimes} 次",
                        valueColor = lessonColor,
                        footnote = if (state.hasPrev) ratioText(state.lessonRatio) else null,
                        modifier = Modifier.weight(1f)
                    )
                    OverviewCard(
                        label = "缴费课时",
                        value = formatLessonNumber(state.payHours),
                        unit = "课时 ｜ ${state.payTimes} 笔",
                        valueColor = payColor,
                        footnote = if (state.hasPrev) ratioText(state.payRatio) else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OverviewCard(
                        label = "净变化",
                        value = (if (state.netHours > 0) "+" else "") + formatLessonNumber(state.netHours),
                        unit = "缴费 - 上课",
                        valueColor = if (state.netHours < 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OverviewCard(
                        label = "涉及人数",
                        value = "${state.studentCount} 生 ${state.teacherCount} 师",
                        unit = "按上课记录统计",
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                // 收入单独占一行：金额位数不定，两栏会挤
                val missingAmount = state.payTimes - state.incomeTimes
                OverviewCard(
                    label = "本期收入",
                    value = "¥${formatAmount(state.income)}",
                    unit = if (missingAmount > 0) {
                        "共 ${state.incomeTimes} 笔，$missingAmount 笔旧记录未填金额"
                    } else {
                        "共 ${state.incomeTimes} 笔"
                    },
                    valueColor = payColor,
                    footnote = if (state.hasPrev) ratioText(state.incomeRatio) else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ====================== 收入对比课时消耗 ======================
            StatSection(title = "收入与课时消耗（估算） · ${state.filter.periodLabel()}") {
                val avgPrice = state.avgPricePerLesson
                if (avgPrice == null) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EmptyHint(text = "本期没有填写金额的缴费，无法折算课时消耗")
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AmountRow(
                            label = "本期收入",
                            value = "¥${formatAmount(state.income)}",
                            valueColor = payColor
                        )
                        AmountRow(
                            label = "课时消耗折算",
                            value = "¥${formatAmount(state.consumedAmount)}",
                            valueColor = lessonColor
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        AmountRow(
                            label = "差额（收入 - 消耗）",
                            value = (if (state.netAmount > 0) "+" else "") + "¥${formatAmount(state.netAmount)}",
                            valueColor = if (state.netAmount < 0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = "按本期平均单价 ¥${formatAmount(avgPrice)}/课时 折算，" +
                                    "口径：本期上课 ${formatLessonNumber(state.lessonHours)} 课时",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ====================== 月度趋势 ======================
            StatSection(title = "近 6 个月课时走势") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(color = lessonColor, text = "上课课时")
                        Spacer(modifier = Modifier.width(14.dp))
                        LegendDot(color = payColor, text = "缴费课时")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (state.trend.all { it.lessonHours == 0f && it.payHours == 0f }) {
                        EmptyHint(text = "近 6 个月还没有记录")
                    } else {
                        MonthTrendChart(
                            trend = state.trend,
                            lessonColor = lessonColor,
                            payColor = payColor
                        )
                    }
                }
            }

            // ====================== 学生榜 ======================
            StatSection(title = "学生课时榜 · ${state.filter.periodLabel()}") {
                if (state.studentRanking.isEmpty()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EmptyHint(text = "当前条件下暂无上课记录")
                    }
                } else {
                    val maxHours = state.studentRanking.first().hours
                    state.studentRanking.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        RankRow(
                            index = index,
                            item = item,
                            maxHours = maxHours,
                            color = lessonColor
                        )
                    }
                }
            }

            // ====================== 教师榜 ======================
            StatSection(title = "教师课时榜 · ${state.filter.periodLabel()}") {
                if (state.teacherRanking.isEmpty()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EmptyHint(text = "当前条件下暂无上课记录")
                    }
                } else {
                    val maxHours = state.teacherRanking.first().hours
                    state.teacherRanking.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        RankRow(
                            index = index,
                            item = item,
                            maxHours = maxHours,
                            color = lessonColor
                        )
                    }
                }
            }

            // ====================== 科目分布 ======================
            StatSection(title = "按科目分布 · ${state.filter.periodLabel()}") {
                if (state.subjectDistribution.isEmpty()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        EmptyHint(text = "当前条件下暂无上课记录")
                    }
                } else {
                    val maxHours = state.subjectDistribution.first().hours
                    state.subjectDistribution.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        SubjectRow(
                            item = item,
                            maxHours = maxHours,
                            color = lessonColor
                        )
                    }
                }
            }

            // ====================== 课时预警 ======================
            if (state.lowBalance.isNotEmpty()) {
                StatSection(title = "课时预警 · 剩余 ≤ 2 课时") {
                    state.lowBalance.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (item.remain < 0f) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                                modifier = Modifier.width(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (item.remain < 0f) {
                                    "已欠 ${formatLessonNumber(-item.remain)} 课时"
                                } else {
                                    "剩 ${formatLessonNumber(item.remain)} 课时"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.remain < 0f) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // ====================== 欠费名单 ======================
            if (state.arrears.isNotEmpty()) {
                StatSection(title = "欠费名单 · 剩余课时为负") {
                    state.arrears.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(18.dp)
                            )
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "已欠 ${formatLessonNumber(-item.remain)} 课时",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Text(
                        text = "口径：缴费课时 - 上课课时 为负数的在读学生，按欠课时从多到少排列（不受上方筛选影响）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            Text(
                text = "统计口径：上课课时按上课记录汇总，缴费课时按缴费记录汇总，全部为本机数据。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * 概览数字卡
 */
@Composable
private fun OverviewCard(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    footnote: String? = null
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = valueColor,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (footnote != null) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * 金额对比里的一行：左标签右金额
 */
@Composable
private fun AmountRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = valueColor
        )
    }
}

/**
 * 环比文案：上期为 0 时返回 null（显示「—」不如不显示）
 */
private fun ratioText(ratio: Float?): String {
    if (ratio == null) return "较上期 —"
    val percent = (kotlin.math.abs(ratio) * 100).roundToInt()
    return when {
        percent == 0 -> "较上期 持平"
        ratio > 0f -> "较上期 ↑ $percent%"
        else -> "较上期 ↓ $percent%"
    }
}

/**
 * 分组卡片：标题 + 白色圆角卡
 */
@Composable
private fun StatSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column { content() }
        }
    }
}

/**
 * 图例圆点
 */
@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 近 6 个月的柱子：每个月两根柱（上课 / 缴费），高度按最大值等比缩放
 */
@Composable
private fun MonthTrendChart(
    trend: List<MonthBar>,
    lessonColor: Color,
    payColor: Color
) {
    val maxValue = maxOf(
        trend.maxOfOrNull { maxOf(it.lessonHours, it.payHours) } ?: 0f,
        1f
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        trend.forEach { bar ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.height(CHART_HEIGHT),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TrendBar(fraction = bar.lessonHours / maxValue, color = lessonColor)
                    TrendBar(fraction = bar.payHours / maxValue, color = payColor)
                }
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

/**
 * 单根柱子，值为 0 时不画，但保留占位宽度保证两根柱不错位
 */
@Composable
private fun TrendBar(fraction: Float, color: Color) {
    val height = (CHART_HEIGHT * fraction.coerceIn(0f, 1f))
    Box(
        modifier = Modifier
            .width(9.dp)
            .height(if (fraction > 0f) height.coerceAtLeast(3.dp) else 0.dp)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
            .background(color)
    )
}

/**
 * 排行榜单行：名次 + 姓名 + 课时 + 比例条
 */
@Composable
private fun RankRow(
    index: Int,
    item: RankItem,
    maxHours: Float,
    color: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(18.dp)
            )
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${formatLessonNumber(item.hours)} 课时",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = " · ${item.times} 次",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            val fraction = if (maxHours > 0f) (item.hours / maxHours).coerceIn(0f, 1f) else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

/**
 * 科目分布单行：科目 + 课时 + 次数 + 占比
 */
@Composable
private fun SubjectRow(
    item: SubjectItem,
    maxHours: Float,
    color: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${formatLessonNumber(item.hours)} 课时 · ${item.times} 次",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${(item.share * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            val fraction = if (maxHours > 0f) (item.hours / maxHours).coerceIn(0f, 1f) else 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

/**
 * 空状态提示
 */
@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** 柱子区域高度 */
private val CHART_HEIGHT = 96.dp