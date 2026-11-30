package com.ark.lessonrecord.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.viewmodel.StudentViewModel
import com.ark.lessonrecord.viewmodel.StudentViewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState

@Composable
fun StudentDetailPage(
    repository: LessonRepository,
    studentId: Long,
    onBack: () -> Unit
) {
    val viewModel: StudentViewModel = viewModel(factory = StudentViewModelFactory(repository))
    val scope = rememberCoroutineScope()

    val studentInfo by viewModel.getStudentInfo(studentId)
        .collectAsState(initial = null)
    val stat by viewModel.getStudentLessonStat(studentId)
        .collectAsState(initial = Triple(0f, 0f, 0f))
    val payList by viewModel.getPaymentList(studentId)
        .collectAsState(initial = emptyList())
    val lessonList by viewModel.getLessonList(studentId)
        .collectAsState(initial = emptyList())

    var showPayDialog by remember { mutableStateOf(false) }
    var showLessonDialog by remember { mutableStateOf(false) }

    val totalPay = stat.first
    val totalConsume = stat.second
    val remain = stat.third

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "< 返回",
                    modifier = Modifier.clickable { onBack() },
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(20.dp))
                Text(
                    text = "学生详情",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
        ) {
            // 学生基础信息卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (studentInfo != null) {
                            Text("姓名：${studentInfo!!.name}", style = MaterialTheme.typography.titleMedium)
                            Text("性别：${studentInfo!!.gender}")
                            Text("学校：${studentInfo!!.school ?: "未填写"}")
                            Text("联系方式：${studentInfo!!.contact ?: "未填写"}")
                        } else {
                            Text("加载中...")
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "总购课：${formatLessonNumber(totalPay)} ｜ 总消耗：${formatLessonNumber(totalConsume)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "剩余课时：${formatLessonNumber(remain)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (remain < 0) Color.Red else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 操作按钮
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { showPayDialog = true }
                    ) {
                        Text("新增购课")
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { showLessonDialog = true }
                    ) {
                        Text("新增上课消耗")
                    }
                }
            }

            // 流水标题
            item {
                Text("记录流水", style = MaterialTheme.typography.titleMedium)
            }

            // 合并两个列表，按时间倒序
            val allRecords = (payList.map { it to true } + lessonList.map { it to false })
                .sortedByDescending {
                    if (it.second) it.first.createTime else it.first.createTime
                }

            if (allRecords.isEmpty()) {
                item {
                    Text("暂无记录", color = Color.Gray)
                }
            } else {
                items(
                    count = allRecords.size,
                    key = { idx -> allRecords[idx].first.id }
                ) { idx ->
                    val (record, isPay) = allRecords[idx]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val timeStr = if (isPay) {
                                formatTime((record as PaymentRecord).createTime)
                            } else {
                                formatTime((record as LessonRecord).createTime)
                            }
                            val lessonNum = if (isPay) {
                                (record as PaymentRecord).lessonCount
                            } else {
                                (record as LessonRecord).lessonCount
                            }
                            val remark = if (isPay) {
                                (record as PaymentRecord).remark
                            } else {
                                (record as LessonRecord).remark
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = if (isPay) "✅ 购课" else "📖 上课消耗")
                                Text(text = timeStr, color = Color.Gray)
                            }
                            Text(
                                text = "课时：+${formatLessonNumber(lessonNum)}",
                                color = if (isPay) Color(0xFF2E7D32) else Color(0xFFC62828)
                            )
                            if (!remark.isNullOrBlank()) {
                                Text("备注：$remark", color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    // 新增购课弹窗
    if (showPayDialog) {
        var lessonInput by remember { mutableStateOf("") }
        var remarkInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("新增购课记录") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("课时数量 *", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = lessonInput,
                            onValueChange = { lessonInput = it },
                            placeholder = { Text("正数，例如 10 或 2.5", color = Color.Gray.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("备注", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = remarkInput,
                            onValueChange = { remarkInput = it },
                            placeholder = { Text("可选，例如：暑假班缴费", color = Color.Gray.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = lessonInput.toFloatOrNull()?.let { it > 0 } == true,
                    onClick = {
                        val num = lessonInput.toFloat()
                        scope.launch {
                            viewModel.addPayment(
                                PaymentRecord(
                                    studentId = studentId,
                                    lessonCount = num,
                                    remark = remarkInput.ifBlank { null }
                                )
                            )
                        }
                        showPayDialog = false
                    }
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                Button(onClick = { showPayDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 新增上课消耗弹窗
    if (showLessonDialog) {
        var lessonInput by remember { mutableStateOf("") }
        var remarkInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLessonDialog = false },
            title = { Text("新增上课消耗记录") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("消耗课时 *", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = lessonInput,
                            onValueChange = { lessonInput = it },
                            placeholder = { Text("正数，例如 1 或 0.5", color = Color.Gray.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("备注", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = remarkInput,
                            onValueChange = { remarkInput = it },
                            placeholder = { Text("可选，例如：一对一物理课", color = Color.Gray.copy(alpha = 0.5f)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = lessonInput.toFloatOrNull()?.let { it > 0 } == true,
                    onClick = {
                        val num = lessonInput.toFloat()
                        scope.launch {
                            viewModel.addLesson(
                                LessonRecord(
                                    studentId = studentId,
                                    lessonCount = num,
                                    remark = remarkInput.ifBlank { null }
                                )
                            )
                        }
                        showLessonDialog = false
                    }
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                Button(onClick = { showLessonDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}