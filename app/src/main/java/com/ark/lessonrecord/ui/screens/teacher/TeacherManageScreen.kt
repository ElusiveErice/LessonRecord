package com.ark.lessonrecord.ui.screens.teacher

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
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.SearchBarField
import com.ark.lessonrecord.ui.theme.TeacherTheme

/**
 * 教师管理页（二级页面）：从设置页进入，带返回和新增，支持关键字搜索
 * @param onBack 返回
 * @param onTeacherClick 点击教师卡片进入详情
 * @param onAddTeacher 点击右上角新增，跳转新增教师页
 * @param onOpenTrash 点击右上角回收站，查看已删除教师
 */
@Composable
fun TeacherManageScreen(
    onBack: () -> Unit,
    onTeacherClick: (Long) -> Unit,
    onAddTeacher: () -> Unit,
    onOpenTrash: () -> Unit,
    vm: TeacherViewModel = getTeacherVm()
) {
    val teacherList by vm.uiTeacherList.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var showDeleteTeacherDialog by remember { mutableStateOf(false) }
    var deletingTeacher: Teacher? by remember { mutableStateOf(null) }

    // 搜姓名 / 授课科目 / 联系方式，忽略大小写与首尾空格
    val filteredList by remember(teacherList, query) {
        derivedStateOf { filterTeachers(teacherList, query) }
    }

    TeacherTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AppTopBar(
                    title = "教师管理",
                    onBack = onBack,
                    actions = {
                        TextButton(onClick = onOpenTrash) {
                            Text("回收站", color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onAddTeacher) {
                            Icon(Icons.Filled.Add, contentDescription = "新增教师")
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
                    placeholder = "搜索姓名 / 科目 / 联系方式"
                )

                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (teacherList.isEmpty()) {
                                "暂无教师，点击右上角新增"
                            } else {
                                "没有匹配的教师"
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
                            key = { index -> filteredList[index].teacher.id }
                        ) { index ->
                            val item = filteredList[index]
                            TeacherItem(
                                teacher = item.teacher,
                                totalLessonCount = item.totalLessonCount,
                                onClick = { onTeacherClick(item.teacher.id) },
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

        if (showDeleteTeacherDialog && deletingTeacher != null) {
            AlertDialog(
                onDismissRequest = { showDeleteTeacherDialog = false },
                title = { Text("确认删除") },
                text = { Text("确定要删除教师【${deletingTeacher!!.name}】吗？可在回收站中恢复。") },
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

/**
 * 按关键字过滤教师：姓名 / 授课科目 / 联系方式，任一命中即保留；关键字为空时原样返回
 */
private fun filterTeachers(
    list: List<TeacherListItem>,
    query: String
): List<TeacherListItem> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return list
    return list.filter { item ->
        val t = item.teacher
        t.name.contains(keyword, ignoreCase = true) ||
            t.subject.contains(keyword, ignoreCase = true) ||
            t.contact?.contains(keyword, ignoreCase = true) == true
    }
}