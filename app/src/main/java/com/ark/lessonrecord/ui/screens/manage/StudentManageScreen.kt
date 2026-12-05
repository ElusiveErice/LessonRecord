package com.ark.lessonrecord.ui.screens.manage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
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
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.theme.StudentTheme

/**
 * 学生管理页（二级页面）：从设置页进入，带返回和新增
 * @param onBack 返回
 * @param onStudentClick 点击学生卡片进入详情
 */
@Composable
fun StudentManageScreen(
    onBack: () -> Unit,
    onStudentClick: (Long) -> Unit,
    vm: ManageViewModel = getManageVm()
) {
    val studentList by vm.uiStudentList.collectAsState()

    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showDeleteStudentDialog by remember { mutableStateOf(false) }
    var deletingStudent: Student? by remember { mutableStateOf(null) }

    StudentTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = "学生管理",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showAddStudentDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = "新增学生")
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
                if (studentList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无学生，点击右上角新增",
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(
                            count = studentList.size,
                            key = { index -> studentList[index].student.id }
                        ) { index ->
                            val item = studentList[index]
                            StudentItem(
                                student = item.student,
                                remainLessonCount = item.remainLessonCount,
                                onClick = { onStudentClick(item.student.id) },
                                onDeleteClick = {
                                    deletingStudent = item.student
                                    showDeleteStudentDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showAddStudentDialog) {
            AddStudentDialog(
                onDismiss = { showAddStudentDialog = false },
                onConfirm = { name, gender, school, contact ->
                    vm.addStudent(
                        Student(
                            name = name,
                            gender = gender,
                            school = school,
                            contact = contact,
                            isDeleted = false
                        )
                    )
                    showAddStudentDialog = false
                }
            )
        }

        if (showDeleteStudentDialog && deletingStudent != null) {
            AlertDialog(
                onDismissRequest = { showDeleteStudentDialog = false },
                title = { Text("确认删除") },
                text = { Text("确定要软删除学生【${deletingStudent!!.name}】吗？") },
                confirmButton = {
                    TextButton(onClick = {
                        vm.softDeleteStudent(deletingStudent!!.id)
                        showDeleteStudentDialog = false
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteStudentDialog = false }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}