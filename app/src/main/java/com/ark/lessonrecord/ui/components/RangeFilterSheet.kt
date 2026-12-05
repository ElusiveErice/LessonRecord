package com.ark.lessonrecord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.utils.formatMonthDay
import com.ark.lessonrecord.utils.localDayStartToUtcDayMillis
import com.ark.lessonrecord.utils.todayLocalDayStart
import com.ark.lessonrecord.utils.utcDayMillisToLocalDayStart

/**
 * 筛选条：显示当前筛选摘要，点击打开筛选面板
 * @param text 摘要文字，例如 "本月 · 张三"
 * @param active 是否已有条件生效（生效时文字用主色，并出现清除按钮）
 */
@Composable
fun FilterBar(
    text: String,
    active: Boolean,
    onOpen: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "筛选",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        )
        if (active) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "清除筛选",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(20.dp)
                .padding(end = 2.dp)
        )
    }
}

/**
 * 筛选面板：期间（含自定义起止日期）+ 可选的按学生/教师过滤
 * @param students 可选学生列表（仅 showStudent 时使用）
 * @param teachers 可选教师列表（仅 showTeacher 时使用）
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RangeFilterSheet(
    filter: RangeFilter,
    onDismiss: () -> Unit,
    onConfirm: (RangeFilter) -> Unit,
    title: String = "筛选",
    students: List<Student> = emptyList(),
    teachers: List<Teacher> = emptyList(),
    showStudent: Boolean = false,
    showTeacher: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(filter) { mutableStateOf(filter) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    // ====================== 日期选择 ======================
    if (showStartPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayStartToUtcDayMillis(
                draft.customStart ?: todayLocalDayStart()
            )
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        draft = draft.copy(
                            period = FilterPeriod.CUSTOM,
                            customStart = utcDayMillisToLocalDayStart(it)
                        )
                    }
                    showStartPicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }

    if (showEndPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDayStartToUtcDayMillis(
                draft.customEnd ?: todayLocalDayStart()
            )
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        draft = draft.copy(
                            period = FilterPeriod.CUSTOM,
                            customEnd = utcDayMillisToLocalDayStart(it)
                        )
                    }
                    showEndPicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            // ====================== 期间 ======================
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "统计期间",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = draft.period == period,
                            onClick = {
                                draft = draft.copy(
                                    period = period,
                                    // 刚切到自定义时给个合理默认：本月 1 号 ~ 今天
                                    customStart = if (period == FilterPeriod.CUSTOM && draft.customStart == null) {
                                        currentMonthStart()
                                    } else {
                                        draft.customStart
                                    },
                                    customEnd = if (period == FilterPeriod.CUSTOM && draft.customEnd == null) {
                                        todayLocalDayStart()
                                    } else {
                                        draft.customEnd
                                    }
                                )
                            },
                            label = { Text(period.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // 自定义才展开起止日期
                if (draft.period == FilterPeriod.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DateBox(
                            label = "开始日期",
                            value = draft.customStart,
                            onClick = { showStartPicker = true },
                            modifier = Modifier.weight(1f)
                        )
                        DateBox(
                            label = "结束日期",
                            value = draft.customEnd,
                            onClick = { showEndPicker = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ====================== 学生 ======================
            if (showStudent) {
                val allOption = remember { Student(id = -1L, name = "全部学生", gender = "") }
                val options = remember(students) { listOf(allOption) + students }
                CommonDropdownSelect(
                    items = options,
                    selected = options.firstOrNull { it.id == (draft.studentId ?: -1L) } ?: allOption,
                    displayText = { it.name },
                    onItemSelect = { student ->
                        draft = draft.copy(studentId = student.id.takeIf { it > 0L })
                    },
                    label = "学生",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ====================== 教师 ======================
            if (showTeacher) {
                val allOption = remember { Teacher(id = -1L, name = "全部教师", gender = "", subject = "") }
                val options = remember(teachers) { listOf(allOption) + teachers }
                CommonDropdownSelect(
                    items = options,
                    selected = options.firstOrNull { it.id == (draft.teacherId ?: -1L) } ?: allOption,
                    displayText = { it.name },
                    onItemSelect = { teacher ->
                        draft = draft.copy(teacherId = teacher.id.takeIf { it > 0L })
                    },
                    label = "教师",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ====================== 底部按钮 ======================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { draft = RangeFilter() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("重置")
                }
                Button(
                    onClick = {
                        // 起止顺序反了自动纠正，避免空列表让用户困惑
                        val start = draft.customStart
                        val end = draft.customEnd
                        val fixed = if (
                            draft.period == FilterPeriod.CUSTOM &&
                            start != null && end != null && start > end
                        ) {
                            draft.copy(customStart = end, customEnd = start)
                        } else {
                            draft
                        }
                        onConfirm(fixed)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("确定")
                }
            }
        }
    }
}

/**
 * 自定义日期框：只读输入框 + 透明点击层（和新增页的日期字段同一套做法）
 */
@Composable
private fun DateBox(
    label: String,
    value: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value?.let { formatMonthDay(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text("未设置") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.DateRange,
                    contentDescription = "选择日期"
                )
            }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onClick)
        )
    }
}