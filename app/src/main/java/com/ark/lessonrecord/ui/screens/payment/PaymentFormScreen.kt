package com.ark.lessonrecord.ui.screens.payment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.CommonDropdownSelect
import com.ark.lessonrecord.utils.filterDecimalInput
import com.ark.lessonrecord.utils.formatAmountInput
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay
import com.ark.lessonrecord.utils.localDayStartToUtcDayMillis
import com.ark.lessonrecord.utils.todayLocalDayStart
import com.ark.lessonrecord.utils.utcDayMillisToLocalDayStart

/**
 * 缴费记录表单页：新增与编辑共用
 * @param onBack 返回上一页
 * @param paymentId 传 null 为新增；传缴费记录 id 为编辑，进入时读取原值回显
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentFormScreen(
    onBack: () -> Unit,
    paymentId: Long? = null,
    viewModel: PaymentRecordViewModel = getPaymentRecordVm()
) {
    val isEdit = paymentId != null
    val studentList by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())

    var selectedStudentId by remember { mutableLongStateOf(-1L) }
    var lessonCountText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var remark by remember { mutableStateOf("") }
    var payDateTs by remember { mutableLongStateOf(todayLocalDayStart()) }

    var showDatePicker by remember { mutableStateOf(false) }

    var errorStudent by remember { mutableStateOf(false) }
    var errorLessonCount by remember { mutableStateOf(false) }
    var errorAmount by remember { mutableStateOf(false) }

    // 编辑模式：原始记录 + 是否已读完
    var origin by remember { mutableStateOf<PaymentRecord?>(null) }
    var loaded by remember { mutableStateOf(!isEdit) }
    var notFound by remember { mutableStateOf(false) }

    LaunchedEffect(paymentId) {
        if (paymentId != null) {
            val record = viewModel.findPayment(paymentId)
            if (record == null) {
                notFound = true
            } else {
                origin = record
                selectedStudentId = record.studentId
                lessonCountText = formatLessonNumber(record.payLessonCount)
                // 金额是 Double?，整数时去掉多余的 .0 尾巴
                amountText = record.amount?.let { formatAmountInput(it) }.orEmpty()
                remark = record.remark.orEmpty()
                payDateTs = record.payDate
            }
            loaded = true
        }
    }

    val selectedStudent = studentList.firstOrNull { it.id == selectedStudentId }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayStartToUtcDayMillis(payDateTs)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        payDateTs = utcDayMillisToLocalDayStart(it)
                    }
                    showDatePicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (isEdit) "编辑缴费记录" else "新增缴费记录",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        when {
            // 编辑模式还没读到数据
            !loaded -> {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("加载中…")
                }
            }

            // 记录已被删除
            notFound -> {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("这条缴费记录已不存在")
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 缴费日期：只读输入框 + 透明覆盖层接管点击，避免只读状态下点不动
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = formatMonthDay(payDateTs),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("缴费日期") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.DateRange,
                                    contentDescription = "选择日期"
                                )
                            }
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showDatePicker = true }
                        )
                    }

                    CommonDropdownSelect(
                        items = studentList,
                        selected = selectedStudent,
                        displayText = { it.name },
                        onItemSelect = {
                            selectedStudentId = it.id
                            errorStudent = false
                        },
                        label = "学生*",
                        isError = errorStudent,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = lessonCountText,
                        onValueChange = { input ->
                            // 只保留数字和一个小数点，支持 1.5 这种课时
                            val filtered = buildString {
                                var dotCount = 0
                                for (c in input) {
                                    when {
                                        c.isDigit() -> append(c)
                                        c == '.' && dotCount == 0 -> {
                                            append(c)
                                            dotCount++
                                        }
                                    }
                                }
                            }
                            lessonCountText = filtered
                            errorLessonCount = false
                        },
                        label = { Text("预缴课时数*") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = errorLessonCount,
                        supportingText = if (errorLessonCount) {
                            { Text("请输入大于 0 的课时数") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            // 金额同样只留数字和一个小数点，最多两位小数
                            amountText = filterDecimalInput(input, maxDecimals = 2)
                            errorAmount = false
                        },
                        label = { Text("实收金额(元)*") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = errorAmount,
                        supportingText = if (errorAmount) {
                            { Text("请输入大于 0 的金额") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("备注(选填)") },
                        placeholder = { Text("如：转账、现金、优惠课时等") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 4
                    )

                    Button(
                        onClick = {
                            val count = lessonCountText.toFloatOrNull()
                            val amount = amountText.toDoubleOrNull()
                            val errStu = selectedStudentId <= 0L
                            val errCount = count == null || count <= 0f
                            val errAmount = amount == null || amount <= 0.0

                            errorStudent = errStu
                            errorLessonCount = errCount
                            errorAmount = errAmount

                            if (!errStu && !errCount && !errAmount) {
                                val current = origin
                                if (current != null) {
                                    // 编辑：保留 id，只改表单字段
                                    viewModel.updatePayment(
                                        current.copy(
                                            studentId = selectedStudentId,
                                            payLessonCount = count!!,
                                            payDate = payDateTs,
                                            amount = amount,
                                            remark = remark.trim().ifBlank { null }
                                        )
                                    ) { onBack() }
                                } else {
                                    viewModel.insertPayment(
                                        PaymentRecord(
                                            studentId = selectedStudentId,
                                            payLessonCount = count!!,
                                            payDate = payDateTs,
                                            amount = amount,
                                            remark = remark.trim().ifBlank { null }
                                        )
                                    ) { onBack() }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("保存")
                    }

                    if (isEdit) {
                        Text(
                            text = "修改后该学生的剩余课时会按新数值重新计算",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}