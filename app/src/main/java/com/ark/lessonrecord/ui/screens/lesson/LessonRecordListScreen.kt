package com.ark.lessonrecord.ui.screens.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay

/**
 * 上课记录列表页（一级页面，带顶栏，新增入口在顶栏右侧）
 * @param navigateToEditLesson 跳转编辑
 * @param navigateToAddLesson 跳转新增
 */
@Composable
fun LessonRecordListScreen(
    navigateToEditLesson: (Long) -> Unit,
    navigateToAddLesson: () -> Unit,
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    val listUiState by viewModel.uiRecordListState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val students by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teachers by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingDeleteRecord: LessonRecord? by remember { mutableStateOf(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // 筛选摘要：期间 +（可选）学生 +（可选）教师
    val filterSummary = buildString {
        append(filter.periodLabel())
        filter.studentId?.let { id ->
            append(" · ")
            append(students.firstOrNull { it.id == id }?.name ?: "指定学生")
        }
        filter.teacherId?.let { id ->
            append(" · 教师 ")
            append(teachers.firstOrNull { it.id == id }?.name ?: "指定教师")
        }
    }

    if (showFilterSheet) {
        RangeFilterSheet(
            filter = filter,
            students = students,
            teachers = teachers,
            showStudent = true,
            showTeacher = true,
            onDismiss = { showFilterSheet = false },
            onConfirm = { viewModel.setFilter(it) }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "上课记录",
                actions = {
                    IconButton(onClick = navigateToAddLesson) {
                        Icon(Icons.Filled.Add, contentDescription = "新增上课记录")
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
            FilterBar(
                text = filterSummary,
                active = filter.isActive,
                onOpen = { showFilterSheet = true },
                onClear = { viewModel.clearFilter() }
            )

            Box(modifier = Modifier.fillMaxSize()) {
                if (listUiState.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (filter.isActive) {
                                "没有符合条件的上课记录\n试试调整筛选条件"
                            } else {
                                "暂无上课记录\n点击右上角按钮新增"
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(
                            count = listUiState.size,
                            key = { index -> listUiState[index].record.id }
                        ) { index ->
                            val item = listUiState[index]
                            LessonRecordItem(
                                item = item,
                                onClick = { navigateToEditLesson(item.record.id) },
                                onDelete = {
                                    pendingDeleteRecord = item.record
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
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
                            pendingDeleteRecord?.let { viewModel.deleteLesson(it) }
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
}

/**
 * 单条上课记录卡片
 */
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
        // 卡片用本页主题色（灰蓝），和其他页面的卡片区分开
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // 第一行：日期 + 学生
                Text(
                    text = "${formatMonthDay(item.record.lessonDate)}  ${item.studentName}",
                    style = MaterialTheme.typography.headlineSmall
                )
                // 第二行：科目、教师、课时
                Text(
                    text = "${item.record.subject} ｜ 教师：${item.teacherName} ｜ 课时：${
                        formatLessonNumber(item.record.lessonCount)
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