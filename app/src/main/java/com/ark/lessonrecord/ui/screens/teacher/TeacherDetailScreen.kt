package com.ark.lessonrecord.ui.screens.teacher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.ui.components.summaryText
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordWithNames
import com.ark.lessonrecord.ui.theme.TeacherTheme
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay

/**
 * 教师详情页：顶部累计课时 + 上课流水 / 学生课时两个Tab
 * 两个Tab共用一套筛选（期间 + 可选学生）
 * @param teacherId 教师id
 * @param onBack 返回上一页
 * @param onEdit 点击右上角进入编辑教师页
 * @param onEditLesson 点击上课流水进入编辑上课记录页
 */
@Composable
fun TeacherDetailScreen(
    teacherId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onEditLesson: (Long) -> Unit,
    viewModel: TeacherDetailViewModel = getTeacherDetailVm(teacherId)
) {
    val uiState by viewModel.uiState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val students by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    var tabIndex by remember { mutableIntStateOf(0) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val tabTitles = listOf("上课流水", "学生课时")

    val filterSummary = filter.summaryText(
        studentName = filter.studentId?.let { id -> students.firstOrNull { it.id == id }?.name },
        teacherName = null
    )

    if (showFilterSheet) {
        RangeFilterSheet(
            filter = filter,
            students = students,
            showStudent = true,
            title = "筛选上课流水",
            onDismiss = { showFilterSheet = false },
            onConfirm = { viewModel.setFilter(it) }
        )
    }

    TeacherTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = uiState.teacher?.name ?: "教师详情",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = { onEdit(teacherId) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑教师")
                        }
                    }
                )
            }
        ) { innerPadding ->
            val teacher = uiState.teacher
            if (teacher == null) {
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("加载中…")
                }
                return@Scaffold
            }

            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                TeacherHeaderCard(uiState)

                FilterBar(
                    text = filterSummary,
                    active = filter.isActive,
                    onOpen = { showFilterSheet = true },
                    onClear = { viewModel.clearFilter() }
                )

                PrimaryTabRow(selectedTabIndex = tabIndex) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = tabIndex == index,
                            onClick = { tabIndex = index },
                            text = { Text(title) }
                        )
                    }
                }

                when (tabIndex) {
                    0 -> {
                        if (uiState.lessons.isEmpty()) {
                            EmptyText(
                                text = if (filter.isActive) "当前筛选下暂无上课记录" else "暂无上课记录",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(
                                    count = uiState.lessons.size,
                                    key = { index -> uiState.lessons[index].record.id }
                                ) { index ->
                                    TeacherLessonItem(
                                        item = uiState.lessons[index],
                                        onClick = { onEditLesson(uiState.lessons[index].record.id) }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (uiState.studentHours.isEmpty()) {
                            EmptyText(
                                text = if (filter.isActive) "当前筛选下暂无学生课时" else "暂无学生课时",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            val maxHours = uiState.studentHours.first().hours
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(
                                    count = uiState.studentHours.size,
                                    key = { index -> uiState.studentHours[index].name }
                                ) { index ->
                                    StudentHourRow(
                                        item = uiState.studentHours[index],
                                        maxHours = maxHours,
                                        showDivider = index > 0
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 顶部信息卡：累计课时为主，下面是授课科目和联系方式
 */
@Composable
private fun TeacherHeaderCard(uiState: TeacherDetailUiState) {
    val teacher = uiState.teacher ?: return
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "累计上课课时",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "${formatLessonNumber(uiState.totalLesson)} 课时",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "授课科目：${teacher.subject}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "性别：${teacher.gender}｜联系方式：${teacher.contact ?: "未填写"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * 上课流水行：日期 + 科目，下面是学生
 */
@Composable
private fun TeacherLessonItem(
    item: LessonRecordWithNames,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatMonthDay(item.record.lessonDate)}  ${item.record.subject}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "学生：${item.studentName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = "-${formatLessonNumber(item.record.lessonCount)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 学生课时行：学生名 + 课时 + 次数 + 比例条
 * @param showDivider 是否在顶部画一条淡分割线（首行不画）
 */
@Composable
private fun StudentHourRow(
    item: TeacherStudentHour,
    maxHours: Float,
    showDivider: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )
        }
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${formatLessonNumber(item.hours)} 课时 · ${item.times} 次",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            ) {
                val fraction = if (maxHours > 0f) (item.hours / maxHours).coerceIn(0f, 1f) else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/**
 * 空列表提示
 */
@Composable
private fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}