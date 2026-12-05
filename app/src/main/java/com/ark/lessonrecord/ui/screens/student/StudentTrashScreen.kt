package com.ark.lessonrecord.ui.screens.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.theme.StudentTheme

/**
 * 学生回收站：列出被软删除的学生，可恢复或彻底删除
 * @param onBack 返回学生管理页
 */
@Composable
fun StudentTrashScreen(
    onBack: () -> Unit,
    vm: StudentViewModel = getStudentVm()
) {
    val deletedList by vm.deletedStudentList.collectAsState()
    val message by vm.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var purgingStudent: Student? by remember { mutableStateOf(null) }

    // ViewModel 的提示走 Snackbar 展示
    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    StudentTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { AppTopBar(title = "学生回收站", onBack = onBack) },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                if (deletedList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "回收站是空的", textAlign = TextAlign.Center)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(
                            count = deletedList.size,
                            key = { index -> deletedList[index].id }
                        ) { index ->
                            val student = deletedList[index]
                            TrashStudentItem(
                                student = student,
                                onRestore = { vm.restoreStudent(student.id) },
                                onPurge = { purgingStudent = student }
                            )
                        }
                    }
                }
            }
        }

        if (purgingStudent != null) {
            AlertDialog(
                onDismissRequest = { purgingStudent = null },
                title = { Text("彻底删除") },
                text = {
                    Text("确定要彻底删除学生【${purgingStudent!!.name}】吗？删除后不可恢复。")
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.physicalDeleteStudent(purgingStudent!!)
                        purgingStudent = null
                    }) {
                        Text("彻底删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { purgingStudent = null }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}

/**
 * 回收站里的学生卡片：学生信息 + 恢复/彻底删除两个操作
 */
@Composable
private fun TrashStudentItem(
    student: Student,
    onRestore: () -> Unit,
    onPurge: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = student.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "性别：${student.gender}｜学校：${student.school ?: "未填写"}｜联系方式：${student.contact ?: "未填写"}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onPurge) {
                    Text("彻底删除", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onRestore) {
                    Text("恢复")
                }
            }
        }
    }
}