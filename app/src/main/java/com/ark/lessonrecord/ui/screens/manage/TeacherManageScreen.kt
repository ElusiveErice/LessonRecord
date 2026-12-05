package com.ark.lessonrecord.ui.screens.manage

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.theme.TeacherTheme

/**
 * 教师管理页（二级页面）：从设置页进入，带返回和新增
 * @param onBack 返回
 */
@Composable
fun TeacherManageScreen(
    onBack: () -> Unit,
    vm: ManageViewModel = getManageVm()
) {
    val teacherList by vm.uiTeacherList.collectAsState()

    var showAddTeacherDialog by remember { mutableStateOf(false) }
    var showDeleteTeacherDialog by remember { mutableStateOf(false) }
    var deletingTeacher: Teacher? by remember { mutableStateOf(null) }

    TeacherTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = "教师管理",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { showAddTeacherDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = "新增教师")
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
                if (teacherList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "暂无教师，点击右上角新增",
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(
                            count = teacherList.size,
                            key = { index -> teacherList[index].teacher.id }
                        ) { index ->
                            val item = teacherList[index]
                            TeacherItem(
                                teacher = item.teacher,
                                totalLessonCount = item.totalLessonCount,
                                onClick = {},
                                onDeleteClick = {
                                    deletingTeacher = item.teacher
                                    showDeleteTeacherDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showAddTeacherDialog) {
            AddTeacherDialog(
                onDismiss = { showAddTeacherDialog = false },
                onConfirm = { name, gender, subject, contact ->
                    vm.addTeacher(
                        Teacher(
                            name = name,
                            gender = gender,
                            subject = subject,
                            contact = contact,
                            isDeleted = false
                        )
                    )
                    showAddTeacherDialog = false
                }
            )
        }

        if (showDeleteTeacherDialog && deletingTeacher != null) {
            AlertDialog(
                onDismissRequest = { showDeleteTeacherDialog = false },
                title = { Text("确认删除") },
                text = { Text("确定要软删除教师【${deletingTeacher!!.name}】吗？") },
                confirmButton = {
                    TextButton(onClick = {
                        vm.softDeleteTeacher(deletingTeacher!!.id)
                        showDeleteTeacherDialog = false
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteTeacherDialog = false }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}