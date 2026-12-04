package com.ark.lessonrecord.ui.screens.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay

@Composable
fun LessonRecordListScreen(
    navigateToEditLesson: (Long) -> Unit,
    navigateToAddLesson: () -> Unit,
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    val listUiState by viewModel.uiRecordListState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeleteRecord: LessonRecord? by remember { mutableStateOf(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (listUiState.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "暂无上课记录\n点击右下角按钮新增", modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp)
            ) {
                items(listUiState, key = { it.record.id }) { item ->
                    LessonRecordItem(
                        item = item,
                        onClick = {
                            navigateToEditLesson(item.record.id)
                        },
                        onDelete = {
                            // 点击删除图标，弹出确认框
                            pendingDeleteRecord = item.record
                            showDeleteConfirm = true
                        }
                    )
                }
            }
        }

        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            onClick = { navigateToAddLesson() }
        ) {
            Icon(Icons.Filled.Add, contentDescription = "新增上课记录")
        }

        if (showDeleteConfirm && pendingDeleteRecord != null) {
            AlertDialog(
                onDismissRequest = {
                    showDeleteConfirm = false
                    pendingDeleteRecord = null
                },
                title = { Text("确认删除") },
                text = { Text("该上课记录为流水数据，删除后无法恢复，确定要删除吗？") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteLesson(pendingDeleteRecord!!)
                        showDeleteConfirm = false
                        pendingDeleteRecord = null
                    }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        pendingDeleteRecord = null
                    }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}

@Composable
fun LessonRecordItem(
    item: LessonRecordWithNames,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // 第一行：更大字号 headlineSmall
                Text(
                    text = "${formatMonthDay(item.record.lessonDate)}  ${item.studentName}",
                    style = MaterialTheme.typography.headlineSmall
                )
                // 第二行：更小字号 + 次要淡色
                Text(
                    text = "${item.record.subject} ｜ 教师：${item.teacherName} ｜ 课时：${
                        formatLessonNumber(
                            item.record.lessonCount
                        )
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "删除记录"
                )
            }
        }
    }
}

@Composable
fun getLessonRecordVm(): LessonRecordViewModel {
    val appContext = LocalContext.current.applicationContext
    val db = AppDatabase.getInstance(appContext)
    val repo = LessonRepository(
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        lessonRecordDao = db.lessonRecordDao(),
        paymentRecordDao = db.paymentRecordDao()
    )
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LessonRecordViewModel(repository = repo) as T
        }
    })
}
