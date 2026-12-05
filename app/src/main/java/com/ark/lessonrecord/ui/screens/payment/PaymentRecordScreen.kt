package com.ark.lessonrecord.ui.screens.payment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatAmount
import com.ark.lessonrecord.utils.formatMonthDay

/**
 * 缴费记录列表页（一级页面，带顶栏，新增入口在顶栏右侧）
 * @param navigateToAddPayment 跳转新增缴费记录
 * @param navigateToEditPayment 点击卡片跳转编辑缴费记录
 */
@Composable
fun PaymentRecordScreen(
    navigateToAddPayment: () -> Unit,
    navigateToEditPayment: (Long) -> Unit,
    viewModel: PaymentRecordViewModel = getPaymentRecordVm()
) {
    val listUiState by viewModel.uiPaymentListState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val students by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeletePayment: PaymentRecord? by remember { mutableStateOf(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // 筛选摘要：期间 +（可选）学生
    val filterSummary = buildString {
        append(filter.periodLabel())
        filter.studentId?.let { id ->
            append(" · ")
            append(students.firstOrNull { it.id == id }?.name ?: "指定学生")
        }
    }

    if (showFilterSheet) {
        RangeFilterSheet(
            filter = filter,
            students = students,
            showStudent = true,
            onDismiss = { showFilterSheet = false },
            onConfirm = { viewModel.setFilter(it) }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "缴费记录",
                actions = {
                    IconButton(onClick = navigateToAddPayment) {
                        Icon(Icons.Filled.Add, contentDescription = "新增缴费记录")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                FilterBar(
                    text = filterSummary,
                    active = filter.isActive,
                    onOpen = { showFilterSheet = true },
                    onClear = { viewModel.clearFilter() }
                )

                if (listUiState.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (filter.isActive) {
                                "没有符合条件的缴费记录\n试试调整筛选条件"
                            } else {
                                "暂无缴费记录\n点击右上角按钮新增"
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                    ) {
                        items(
                            count = listUiState.size,
                            key = { index -> listUiState[index].payment.id }
                        ) { index ->
                            val item = listUiState[index]
                            PaymentRecordItem(
                                item = item,
                                onClick = { navigateToEditPayment(item.payment.id) },
                                onDelete = {
                                    pendingDeletePayment = item.payment
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            if (showDeleteConfirm && pendingDeletePayment != null) {
                AlertDialog(
                    onDismissRequest = {
                        showDeleteConfirm = false
                        pendingDeletePayment = null
                    },
                    title = { Text("确认删除") },
                    text = { Text("删掉这条缴费记录后，该学生的剩余课时会相应增加，确定要删除吗？") },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingDeletePayment?.let { viewModel.deletePayment(it) }
                            showDeleteConfirm = false
                            pendingDeletePayment = null
                        }) {
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            showDeleteConfirm = false
                            pendingDeletePayment = null
                        }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

/**
 * 单条缴费记录卡片
 */
@Composable
fun PaymentRecordItem(
    item: PaymentRecordWithName,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        // 卡片用本页主题色（墨绿），和上课记录页的灰蓝卡片区分开
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatMonthDay(item.payment.payDate)}  ${item.studentName}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "预缴课时：${formatLessonNumber(item.payment.payLessonCount)} ｜ 金额：${
                        item.payment.amount?.let { "¥${formatAmount(it)}" } ?: "未填写"
                    } ｜ 备注：${item.payment.remark ?: "无"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "删除缴费记录"
                )
            }
        }
    }
}

/**
 * 构造缴费页面的ViewModel，数据库与仓库在这里统一装配
 */
@Composable
fun getPaymentRecordVm(): PaymentRecordViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PaymentRecordViewModel(repository = container.repository) as T
        }
    })
}