package com.ark.lessonrecord.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.R
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.subjectOptionList
import com.ark.lessonrecord.ui.screens.reminder.getReminderVm
import com.ark.lessonrecord.utils.formatLessonNumber

/**
 * 设置页（一级页面）：人员管理、数据类入口、表单默认值、外观、清理与关于
 */
@Composable
fun SettingsScreen(
    onStudentManage: () -> Unit,
    onTeacherManage: () -> Unit,
    onStatistics: () -> Unit,
    onExport: () -> Unit,
    onReminder: () -> Unit,
    onBackup: () -> Unit,
    viewModel: SettingsViewModel = getSettingsVm()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val clearing by viewModel.clearing.collectAsState()

    // 提醒入口的副标题显示需要关注的人数
    val reminderVm = getReminderVm()
    val reminderState by reminderVm.uiState.collectAsState()
    val attentionCount = reminderState.attentionCount

    var showLessonCountPicker by remember { mutableStateOf(false) }
    var showSubjectPicker by remember { mutableStateOf(false) }
    var showClearMenu by remember { mutableStateOf(false) }
    var clearTarget by remember { mutableStateOf<ClearTarget?>(null) }
    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "设置") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ====================== 管理 ======================
            SettingsGroup(title = "管理") {
                SettingsRow(
                    icon = Icons.Filled.Person,
                    title = "学生管理",
                    onClick = onStudentManage
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Filled.Face,
                    title = "教师管理",
                    onClick = onTeacherManage
                )
            }

            // ====================== 数据 ======================
            SettingsGroup(title = "数据") {
                SettingsRow(
                    icon = Icons.Filled.Star,
                    title = "统计数据",
                    onClick = onStatistics
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Filled.Share,
                    title = "导出数据",
                    onClick = onExport
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Filled.Refresh,
                    title = "备份与恢复",
                    subtitle = "导出整份数据，换手机时用得上",
                    onClick = onBackup
                )
            }

            // ====================== 提醒 ======================
            SettingsGroup(title = "提醒") {
                SettingsRow(
                    icon = Icons.Filled.Notifications,
                    title = "提醒事项",
                    subtitle = if (attentionCount > 0) {
                        "$attentionCount 人需要关注"
                    } else {
                        "课时不足 / 久未上课"
                    },
                    subtitleHighlight = attentionCount > 0,
                    onClick = onReminder
                )
            }

            // ====================== 默认值 ======================
            SettingsGroup(title = "新增上课记录的默认值") {
                SettingsRow(
                    icon = Icons.AutoMirrored.Filled.List,
                    title = "默认课时",
                    trailingText = "${formatLessonNumber(state.defaultLessonCount)} 课时",
                    onClick = { showLessonCountPicker = true }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Filled.Edit,
                    title = "默认科目",
                    trailingText = state.defaultSubjectText,
                    onClick = { showSubjectPicker = true }
                )
            }

            // ====================== 外观 ======================
            SettingsGroup(title = "外观") {
                SettingsSwitchRow(
                    icon = Icons.Filled.Settings,
                    title = "深色模式",
                    subtitle = if (state.forceDark) "始终使用深色" else "关闭时跟随系统设置",
                    checked = state.forceDark,
                    onCheckedChange = viewModel::setForceDark
                )
            }

            // ====================== 其他 ======================
            SettingsGroup(title = "其他") {
                SettingsRow(
                    icon = Icons.Filled.Delete,
                    title = "数据清理",
                    subtitle = "删除前建议先做一次备份",
                    onClick = { showClearMenu = true }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = "关于与反馈",
                    subtitle = "版本 ${appVersion(context)}",
                    onClick = { showAbout = true }
                )
            }

            Text(
                text = "${stringResource(R.string.app_name)} v${appVersion(context)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
    }

    // ====================== 默认课时选择 ======================
    if (showLessonCountPicker) {
        OptionPickerDialog(
            title = "默认课时",
            message = "新增上课记录时自动填入的课时数",
            options = listOf(0.5f, 1f, 1.5f, 2f, 2.5f, 3f).map { it to "${formatLessonNumber(it)} 课时" },
            selected = state.defaultLessonCount,
            onSelect = {
                viewModel.setDefaultLessonCount(it)
                showLessonCountPicker = false
            },
            onDismiss = { showLessonCountPicker = false }
        )
    }

    // ====================== 默认科目选择 ======================
    if (showSubjectPicker) {
        OptionPickerDialog(
            title = "默认科目",
            message = "新增上课记录时自动选中的科目",
            options = (listOf<String?>(null) + subjectOptionList).map {
                it to (it ?: "不预填")
            },
            selected = state.defaultSubject,
            onSelect = {
                viewModel.setDefaultSubject(it)
                showSubjectPicker = false
            },
            onDismiss = { showSubjectPicker = false }
        )
    }

    // ====================== 数据清理：第一步选范围 ======================
    if (showClearMenu) {
        AlertDialog(
            onDismissRequest = { showClearMenu = false },
            title = { Text("数据清理") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ClearTarget.entries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showClearMenu = false
                                    clearTarget = entry
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (entry == ClearTarget.ALL) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "删除后无法撤销，建议先在「备份与恢复」里导出一份。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showClearMenu = false }) { Text("取消") }
            }
        )
    }

    // ====================== 数据清理：第二步确认 ======================
    clearTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { clearTarget = null },
            title = { Text(target.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.confirmText)
                    Text(
                        text = if (target == ClearTarget.ALL) {
                            "包括回收站里的学生和教师，全部删除后无法恢复。"
                        } else {
                            "删除后无法撤销，学生的课时统计会立即变化。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !clearing,
                    onClick = {
                        clearTarget = null
                        viewModel.clear(target) { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "已${target.label}" else "清理失败，请重试",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Text(
                        text = if (target == ClearTarget.ALL) "全部清空" else "确认清空",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { clearTarget = null }) { Text("取消") }
            }
        )
    }

    // ====================== 关于与反馈 ======================
    if (showAbout) {
        AboutDialog(
            version = appVersion(context),
            lessonCount = state.lessonCount,
            paymentCount = state.paymentCount,
            studentCount = state.studentCount,
            teacherCount = state.teacherCount,
            onDismiss = { showAbout = false }
        )
    }
}

/**
 * 单选弹窗：一列选项，选中项右侧打勾
 */
@Composable
private fun <T> OptionPickerDialog(
    title: String,
    message: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .heightIn(min = 44.dp)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (value == selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "已选中",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

/**
 * 关于与反馈：版本与数据规模，加一个复制诊断信息的按钮，方便反馈时贴给我看
 */
@Composable
private fun AboutDialog(
    version: String,
    lessonCount: Int,
    paymentCount: Int,
    studentCount: Int,
    teacherCount: Int,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    // 应用名统一从资源取，以后改名只改 strings.xml 一处
    val appName = stringResource(R.string.app_name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("关于与反馈") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$appName v$version", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "一个完全离线的课时与缴费记录本，数据只存在这台手机上，不上传任何服务器。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "当前数据：上课 $lessonCount 条 ｜ 缴费 $paymentCount 条 ｜ " +
                            "学生 $studentCount 人 ｜ 教师 $teacherCount 人",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "用起来有问题或者想加功能，点下面的按钮把诊断信息复制出来，连同你的描述一起发给我。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val info = buildString {
                    appendLine("$appName v$version")
                    appendLine("Android ${android.os.Build.VERSION.RELEASE}(API ${android.os.Build.VERSION.SDK_INT})")
                    appendLine("设备 ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                    appendLine("上课 $lessonCount 条 / 缴费 $paymentCount 条 / 学生 $studentCount 人 / 教师 $teacherCount 人")
                    append("数据库版本 ${com.ark.lessonrecord.db.AppDatabase.CURRENT_VERSION}")
                }
                clipboard.setText(AnnotatedString(info))
                Toast.makeText(context, "诊断信息已复制", Toast.LENGTH_SHORT).show()
            }) {
                Text("复制诊断信息")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

/**
 * 读当前应用版本号，读不到就显示 1.0
 */
private fun appVersion(context: android.content.Context): String {
    return runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "1.0"
}

/**
 * 一组设置项：标题 + 白色圆角卡片
 */
@Composable
fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column { content() }
        }
    }
}

/**
 * 单条设置项：图标 + 标题（可带副标题）+ 右侧文字 + 箭头
 */
@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    subtitleHighlight: Boolean = false,
    trailingText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (subtitleHighlight) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 带开关的设置项：右侧放一个 Switch，不显示箭头
 */
@Composable
fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * 设置项之间的细分隔线，左侧留出图标宽度
 */
@Composable
fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    )
}