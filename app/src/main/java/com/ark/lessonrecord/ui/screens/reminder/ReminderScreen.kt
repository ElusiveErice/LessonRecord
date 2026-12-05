package com.ark.lessonrecord.ui.screens.reminder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay

/**
 * 提醒事项页：课时不足 + 久未上课，阈值可调
 * @param onBack 返回设置页
 * @param onOpenStudent 点某个学生进入学生详情
 */
@Composable
fun ReminderScreen(
    onBack: () -> Unit,
    onOpenStudent: (Long) -> Unit,
    viewModel: ReminderViewModel = getReminderVm()
) {
    val state by viewModel.uiState.collectAsState()

    // 阈值输入框保留文本态，避免边输入边被格式化刷掉光标
    var lowText by remember(state.lowBalanceThreshold) {
        mutableStateOf(formatLessonNumber(state.lowBalanceThreshold))
    }
    var daysText by remember(state.idleDays) { mutableStateOf(state.idleDays.toString()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "提醒事项", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ====================== 阈值设置 ======================
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "提醒条件", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = lowText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                lowText = filtered
                                filtered.toFloatOrNull()?.let { viewModel.setLowBalanceThreshold(it) }
                            },
                            label = { Text("剩余课时 ≤") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }.take(3)
                                daysText = filtered
                                filtered.toIntOrNull()?.let { viewModel.setIdleDays(it) }
                            },
                            label = { Text("超过几天未上课") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Text(
                        text = "改完立即生效，数据只在本机。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // ====================== 课时不足 ======================
            ReminderSection(
                title = "课时不足 · 剩余 ≤ ${formatLessonNumber(state.lowBalanceThreshold)} 课时",
                count = state.lowBalance.size,
                emptyText = "没有课时不足的学生"
            ) {
                state.lowBalance.forEachIndexed { index, item ->
                    if (index > 0) SectionDivider()
                    val arrears = item.remain < 0f
                    ReminderRow(
                        item = item,
                        rightText = if (arrears) {
                            "已欠 ${formatLessonNumber(-item.remain)} 课时"
                        } else {
                            "剩 ${formatLessonNumber(item.remain)} 课时"
                        },
                        danger = arrears,
                        onClick = { onOpenStudent(item.id) }
                    )
                }
            }

            // ====================== 久未上课 ======================
            ReminderSection(
                title = "久未上课 · 超过 ${state.idleDays} 天没上课",
                count = state.idle.size,
                emptyText = "所有学生近期都上过课"
            ) {
                state.idle.forEachIndexed { index, item ->
                    if (index > 0) SectionDivider()
                    val idleDays = item.idleDays()
                    ReminderRow(
                        item = item,
                        rightText = when {
                            idleDays == null -> "从未上课"
                            idleDays <= 0 -> "今天上过课"
                            else -> "已 $idleDays 天没上课"
                        },
                        danger = idleDays == null,
                        onClick = { onOpenStudent(item.id) }
                    )
                }
            }

            Text(
                text = "提示：只统计在读学生（回收站里的学生不参与提醒）。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * 一个提醒分组的卡片：标题 + 条数 + 内容
 */
@Composable
private fun ReminderSection(
    title: String,
    count: Int,
    emptyText: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count 人",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            if (count == 0) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column { content() }
            }
        }
    }
}

/**
 * 提醒里的一个学生：姓名 + 上次上课日期 + 右侧提示
 */
@Composable
private fun ReminderRow(
    item: ReminderStudent,
    rightText: String,
    danger: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (danger) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = item.lastLessonDate?.let { "上次上课 ${formatMonthDay(it)}" } ?: "还没有上课记录",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text(
            text = rightText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (danger) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}