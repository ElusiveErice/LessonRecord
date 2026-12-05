package com.ark.lessonrecord.ui.screens.teacher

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
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.theme.TeacherTheme

/**
 * 教师回收站：列出被软删除的教师，可恢复或彻底删除
 * @param onBack 返回教师管理页
 */
@Composable
fun TeacherTrashScreen(
    onBack: () -> Unit,
    vm: TeacherViewModel = getTeacherVm()
) {
    val deletedList by vm.deletedTeacherList.collectAsState()
    val message by vm.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var purgingTeacher: Teacher? by remember { mutableStateOf(null) }

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessage()
        }
    }

    TeacherTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { AppTopBar(title = "教师回收站", onBack = onBack) },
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
                            val teacher = deletedList[index]
                            TrashTeacherItem(
                                teacher = teacher,
                                onRestore = { vm.restoreTeacher(teacher.id) },
                                onPurge = { purgingTeacher = teacher }
                            )
                        }
                    }
                }
            }
        }

        if (purgingTeacher != null) {
            AlertDialog(
                onDismissRequest = { purgingTeacher = null },
                title = { Text("彻底删除") },
                text = {
                    Text("确定要彻底删除教师【${purgingTeacher!!.name}】吗？删除后不可恢复。")
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.physicalDeleteTeacher(purgingTeacher!!)
                        purgingTeacher = null
                    }) {
                        Text("彻底删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { purgingTeacher = null }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}

/**
 * 回收站里的教师卡片：教师信息 + 恢复/彻底删除两个操作
 */
@Composable
private fun TrashTeacherItem(
    teacher: Teacher,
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
                text = teacher.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "性别：${teacher.gender}｜授课科目：${teacher.subject}｜联系方式：${teacher.contact ?: "未填写"}",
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