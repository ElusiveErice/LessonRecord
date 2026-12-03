package com.ark.lessonrecord.ui.screens.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.formatTimeStamp

@Composable
fun LessonRecordScreen(
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    val listUiState = viewModel.uiRecordListState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        if (listUiState.value.isEmpty()) {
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
                items(listUiState.value.size, key = { it }) { item ->
                    LessonRecordListItem(
                        item = listUiState.value[item],
                        onClick = {
                            // TODO 跳转编辑页面 navController.navigate(...)
                        }
                    )
                }
            }
        }

        // 新增悬浮按钮
        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            onClick = {
                // TODO 跳转新增上课记录页面
            }
        ) {
            Icon(Icons.Filled.Add, contentDescription = "新增上课记录")
        }
    }
}

@Composable
fun LessonRecordListItem(item: LessonRecordWithNames, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${item.studentName} · ${item.record.subject}",
                style = MaterialTheme.typography.titleMedium
            )
            Text(text = "授课教师：${item.teacherName}")
            Text(text = "课时：${item.record.lessonCount}")
            Text(text = "上课时间：${formatTimeStamp(item.record.lessonDate)}")
        }
    }
}

/**
 * 无Hilt，手动构建ViewModel工厂
 */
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
    return viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
            return LessonRecordViewModel(repository = repo) as T
        }
    })
}