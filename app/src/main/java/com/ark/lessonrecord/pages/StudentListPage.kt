package com.ark.lessonrecord.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.viewmodel.StudentViewModel
import com.ark.lessonrecord.viewmodel.StudentViewModelFactory

@Composable
fun StudentListPage(
    repository: LessonRepository,
    viewModel: StudentViewModel = viewModel(
        factory = StudentViewModelFactory(repository)
    ),
    onStudentClick: (Student) -> Unit = {}
) {
    val studentList by viewModel.activeStudents.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "新增学生")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (studentList.isEmpty()) {
                Text(
                    text = "暂无学生，点击右下角 + 添加学生",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.Gray
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    items(
                        count = studentList.size,
                        key = { index -> studentList[index].id }
                    ) { index ->
                        val student = studentList[index]
                        StudentItem(
                            student = student,
                            viewModel = viewModel,
                            onItemClick = { onStudentClick(student) }
                        )
                    }
                }
            }

            if (showAddDialog) {
                AddStudentDialog(
                    onDismiss = { showAddDialog = false },
                    onConfirm = { newStudent ->
                        viewModel.addStudent(newStudent)
                        showAddDialog = false
                    }
                )
            }
        }
    }
}

@Composable
fun StudentItem(
    student: Student,
    viewModel: StudentViewModel,
    onItemClick: () -> Unit
) {
    val stat by viewModel.getStudentLessonStat(student.id)
        .collectAsState(initial = Triple(0f, 0f, 0f))
    val totalPay = stat.first
    val totalConsume = stat.second
    val remain = stat.third

    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onItemClick() },
        elevation = CardDefaults.cardElevation(3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${student.name} （${student.gender}）",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "学校：${student.school ?: "未填写"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                Text(
                    text = "联系方式：${student.contact ?: "未填写"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
                val remainText = formatLessonNumber(remain)
                val payText = formatLessonNumber(totalPay)
                val consumeText = formatLessonNumber(totalConsume)
                Text(
                    text = "剩余课时：$remainText ｜缴费:$payText 消耗:$consumeText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remain < 0) Color.Red else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = Color.Gray)
            }
        }
    }

    // 删除确认弹窗
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确认删除") },
            text = { Text("确定要删除【${student.name}】吗？删除后历史记录保留。") },
            confirmButton = {
                Button(onClick = {
                    viewModel.softDeleteStudent(student.id)
                    showDeleteConfirm = false
                }) {
                    Text("确认删除")
                }
            },
            dismissButton = {
                Button(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
fun AddStudentDialog(
    onDismiss: () -> Unit,
    onConfirm: (Student) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("男") }
    var school by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增学生") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("姓名") },
                    placeholder = { Text("请输入学生姓名", color = Color.Gray.copy(alpha = 0.5f)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = gender == "男",
                        onClick = { gender = "男" }
                    )
                    Text("男")
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(
                        selected = gender == "女",
                        onClick = { gender = "女" }
                    )
                    Text("女")
                }
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("学校") },
                    placeholder = { Text("XX中学(非必填)", color = Color.Gray.copy(alpha = 0.5f)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("联系方式") },
                    placeholder = {
                        Text(
                            "手机号/QQ (非必填)",
                            color = Color.Gray.copy(alpha = 0.5f)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val student = Student(
                            name = name.trim(),
                            gender = gender,
                            school = school.trim().ifBlank { null },
                            contact = contact.trim().ifBlank { null }
                        )
                        onConfirm(student)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}