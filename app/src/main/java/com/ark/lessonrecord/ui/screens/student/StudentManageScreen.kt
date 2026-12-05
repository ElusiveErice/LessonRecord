package com.ark.lessonrecord.ui.screens.student

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.SearchBarField
import com.ark.lessonrecord.ui.theme.StudentTheme

/**
 * 学生管理页（二级页面）：从设置页进入，带返回和新增，支持关键字搜索
 * @param onBack 返回
 * @param onStudentClick 点击学生卡片进入详情
 * @param onAddStudent 点击右上角新增，跳转新增学生页
 * @param onOpenTrash 点击右上角回收站，查看已删除学生
 */
@Composable
fun StudentManageScreen(
    onBack: () -> Unit,
    onStudentClick: (Long) -> Unit,
    onAddStudent: () -> Unit,
    onOpenTrash: () -> Unit,
    vm: StudentViewModel = getStudentVm()
) {
    val studentList by vm.uiStudentList.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var showDeleteStudentDialog by remember { mutableStateOf(false) }
    var deletingStudent: Student? by remember { mutableStateOf(null) }

    // 搜姓名 / 学校 / 联系方式，忽略大小写与首尾空格
    val filteredList by remember(studentList, query) {
        derivedStateOf { filterStudents(studentList, query) }
    }

    StudentTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = "学生管理",
                    onBack = onBack,
                    actions = {
                        TextButton(onClick = onOpenTrash) {
                            Text("回收站", color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onAddStudent) {
                            Icon(Icons.Filled.Add, contentDescription = "新增学生")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                SearchBarField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索姓名 / 学校 / 联系方式"
                )

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (studentList.isEmpty()) {
                                "暂无学生，点击右上角新增"
                            } else {
                                "没有匹配的学生"
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(
                            count = filteredList.size,
                            key = { index -> filteredList[index].student.id }
                        ) { index ->
                            val item = filteredList[index]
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

        if (showDeleteStudentDialog && deletingStudent != null) {
            AlertDialog(
                onDismissRequest = { showDeleteStudentDialog = false },
                title = { Text("确认删除") },
                text = { Text("确定要删除学生【${deletingStudent!!.name}】吗？可在回收站中恢复。") },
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

/**
 * 按关键字过滤学生：姓名 / 学校 / 联系方式，任一命中即保留；关键字为空时原样返回
 */
private fun filterStudents(
    list: List<StudentListItem>,
    query: String
): List<StudentListItem> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return list
    return list.filter { item ->
        val s = item.student
        s.name.contains(keyword, ignoreCase = true) ||
            s.school?.contains(keyword, ignoreCase = true) == true ||
            s.contact?.contains(keyword, ignoreCase = true) == true
    }
}