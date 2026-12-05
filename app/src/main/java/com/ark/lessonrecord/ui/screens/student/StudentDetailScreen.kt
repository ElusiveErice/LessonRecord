package com.ark.lessonrecord.ui.screens.student

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.FilterPeriod
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.ui.components.summaryText
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordWithNames
import com.ark.lessonrecord.ui.theme.StudentTheme
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatAmount
import com.ark.lessonrecord.utils.formatMonthDay

/**
 * 学生详情页：顶部课时结余 + 缴费流水 / 上课流水两个Tab
 * @param studentId 学生id
 * @param onBack 返回上一页
 * @param onEdit 点击右上角进入编辑学生页
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDetailScreen(
    studentId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onEditLesson: (Long) -> Unit,
    onEditPayment: (Long) -> Unit,
    viewModel: StudentDetailViewModel = getStudentDetailVm(studentId)
) {
    val uiState by viewModel.uiState.collectAsState()
    val paymentFilter by viewModel.paymentFilter.collectAsState()
    val lessonFilter by viewModel.lessonFilter.collectAsState()
    val teachers by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())
    var tabIndex by remember { mutableIntStateOf(0) }
    var showPaymentFilterSheet by remember { mutableStateOf(false) }
    var showLessonFilterSheet by remember { mutableStateOf(false) }
    val tabTitles = listOf("缴费流水", "上课流水")

    // 上课流水的摘要要带上教师名；缴费流水只有期间
    val lessonFilterSummary = lessonFilter.summaryText(
        studentName = null,
        teacherName = lessonFilter.teacherId?.let { id -> teachers.firstOrNull { it.id == id }?.name }
    )

    if (showPaymentFilterSheet) {
        RangeFilterSheet(
            filter = paymentFilter,
            title = "筛选缴费流水",
            onDismiss = { showPaymentFilterSheet = false },
            onConfirm = { viewModel.setPaymentFilter(it) }
        )
    }

    if (showLessonFilterSheet) {
        RangeFilterSheet(
            filter = lessonFilter,
            teachers = teachers,
            showTeacher = true,
            title = "筛选上课流水",
            onDismiss = { showLessonFilterSheet = false },
            onConfirm = { viewModel.setLessonFilter(it) }
        )
    }

    StudentTheme {
        Scaffold(
            topBar = {
                AppTopBar(
                    title = uiState.student?.name ?: "学生详情",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { onEdit(studentId) }) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "编辑学生"
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            val student = uiState.student
            if (student == null) {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("加载中…")
                }
                return@Scaffold
            }

            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                StudentHeaderCard(uiState)

                PrimaryTabRow(selectedTabIndex = tabIndex) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = tabIndex == index,
                            onClick = { tabIndex = index },
                            text = { Text(title) }
                        )
                    }
                }

                when (tabIndex) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            FilterBar(
                                text = paymentFilter.periodLabel(),
                                active = paymentFilter.period != FilterPeriod.ALL,
                                onOpen = { showPaymentFilterSheet = true },
                                onClear = { viewModel.clearPaymentFilter() }
                            )
                            if (uiState.payments.isEmpty()) {
                                EmptyHint(
                                    text = if (paymentFilter.period == FilterPeriod.ALL) {
                                        "暂无缴费记录"
                                    } else {
                                        "当前筛选下暂无缴费流水"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    items(
                                        count = uiState.payments.size,
                                        key = { index -> uiState.payments[index].id }
                                    ) { index ->
                                        PaymentFlowItem(
                                            payment = uiState.payments[index],
                                            onClick = { onEditPayment(uiState.payments[index].id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            FilterBar(
                                text = lessonFilterSummary,
                                active = lessonFilter.isActive,
                                onOpen = { showLessonFilterSheet = true },
                                onClear = { viewModel.clearLessonFilter() }
                            )
                            if (uiState.lessons.isEmpty()) {
                                EmptyHint(
                                    text = if (lessonFilter.isActive) {
                                        "当前筛选下暂无上课记录"
                                    } else {
                                        "暂无上课记录"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    items(
                                        count = uiState.lessons.size,
                                        key = { index -> uiState.lessons[index].record.id }
                                    ) { index ->
                                        LessonFlowItem(
                                            item = uiState.lessons[index],
                                            onClick = { onEditLesson(uiState.lessons[index].record.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 顶部信息卡：剩余课时为主，下面补累计缴费/消耗和学生资料
 */
@Composable
fun StudentHeaderCard(uiState: StudentDetailUiState) {
    val student = uiState.student ?: return
    // 剩余课时为负说明超课时，用红色提示
    val remainColor = if (uiState.remain < 0f) {
        Color(0xFFC0392B)
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "剩余课时",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "${formatLessonNumber(uiState.remain)} 课时",
                style = MaterialTheme.typography.headlineMedium,
                color = remainColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "累计缴费 ${formatLessonNumber(uiState.payTotal)} ｜ 累计消耗 ${
                    formatLessonNumber(uiState.consumeTotal)
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "性别：${student.gender}｜学校：${student.school ?: "未填写"}｜联系方式：${
                    student.contact ?: "未填写"
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * 缴费流水行
 */
@Composable
fun PaymentFlowItem(
    payment: PaymentRecord,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatMonthDay(payment.payDate),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "备注：${payment.remark ?: "无"}｜金额：${
                        payment.amount?.let { "¥${formatAmount(it)}" } ?: "未填写"
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "+${formatLessonNumber(payment.payLessonCount)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * 上课流水行
 */
@Composable
fun LessonFlowItem(
    item: LessonRecordWithNames,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatMonthDay(item.record.lessonDate)}  ${item.record.subject}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "教师：${item.teacherName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "-${formatLessonNumber(item.record.lessonCount)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 空列表提示
 */
@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 构造学生详情页ViewModel，按学生id做key，切换学生时不会复用旧实例
 */
@Composable
fun getStudentDetailVm(studentId: Long): StudentDetailViewModel {
    val container = rememberAppContainer()
    return viewModel(
        key = "student_detail_$studentId",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StudentDetailViewModel(repository = container.repository, studentId = studentId) as T
            }
        }
    )
}