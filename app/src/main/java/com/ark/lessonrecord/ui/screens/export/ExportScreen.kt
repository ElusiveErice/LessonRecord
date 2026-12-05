package com.ark.lessonrecord.ui.screens.export

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.FilterBar
import com.ark.lessonrecord.ui.components.RangeFilterSheet
import com.ark.lessonrecord.ui.components.summaryText
import com.ark.lessonrecord.ui.screens.settings.SettingsGroup

/**
 * 导出数据页
 * 先选范围（期间 + 可选学生/教师），再勾选要导出的数据集 → 生成一个 Excel（每类一个工作表）→ 另存到本地 / 分享
 */
@Composable
fun ExportScreen(
    onBack: () -> Unit,
    viewModel: ExportViewModel = getExportVm()
) {
    val context = LocalContext.current
    val counts by viewModel.counts.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val students by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teachers by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())
    var showFilterSheet by remember { mutableStateOf(false) }

    // 勾选状态存成 String 列表，方便 rememberSaveable 在旋转后还原
    var selectedNames by rememberSaveable {
        mutableStateOf(ArrayList(ExportDataSet.entries.map { it.name }))
    }
    val selectedDataSets = ExportDataSet.entries.filter { it.name in selectedNames }

    val filterSummary = filter.summaryText(
        studentName = filter.studentId?.let { id -> students.firstOrNull { it.id == id }?.name },
        teacherName = filter.teacherId?.let { id -> teachers.firstOrNull { it.id == id }?.name }
    )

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

    // 系统文件选择器：让用户挑一个保存位置
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportViewModel.MIME_XLSX)
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val result = (uiState as? ExportUiState.Done)?.result ?: return@rememberLauncherForActivityResult
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                result.file.inputStream().use { input -> input.copyTo(out) }
            } ?: error("无法写入所选位置")
        }.isSuccess
        Toast.makeText(
            context,
            if (ok) "已保存到所选位置" else "保存失败，请换个位置再试",
            Toast.LENGTH_SHORT
        ).show()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "导出数据", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "勾选要导出的内容，会生成一个 Excel 文件，每类数据一个工作表，可用 WPS 或 Excel 打开。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // ====================== 导出范围 ======================
            FilterBar(
                text = filterSummary,
                active = filter.isActive,
                onOpen = { showFilterSheet = true },
                onClear = { viewModel.clearFilter() },
                // 外层 Column 已经有 12dp 边距，这里不再叠加
                horizontalPadding = 0.dp
            )

            Text(
                text = "导出范围：$filterSummary",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // ====================== 勾选内容 ======================
            SettingsGroup(title = "导出内容") {
                ExportDataSet.entries.forEachIndexed { index, dataSet ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 52.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }
                    ExportOptionRow(
                        dataSet = dataSet,
                        checked = dataSet.name in selectedNames,
                        count = counts.of(dataSet),
                        onCheckedChange = { checked ->
                            val next = selectedNames.toMutableList()
                            if (checked) next.add(dataSet.name) else next.remove(dataSet.name)
                            selectedNames = ArrayList(next)
                            // 勾选变了，之前生成的文件已经对不上，回退到待导出状态
                            if (uiState is ExportUiState.Done) viewModel.reset()
                        }
                    )
                }
            }

            // ====================== 生成按钮 ======================
            // 当前范围内勾选的几类都为空时，没必要生成一个只有表头的文件
            val totalRows = selectedDataSets.sumOf { counts.of(it) }
            val hasRows = selectedDataSets.isNotEmpty() && totalRows > 0

            Button(
                onClick = { viewModel.export(selectedDataSets.toSet()) },
                modifier = Modifier.fillMaxWidth(),
                enabled = hasRows && uiState !is ExportUiState.Working
            ) {
                if (uiState is ExportUiState.Working) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("正在生成…")
                } else {
                    Text(if (uiState is ExportUiState.Done) "重新生成文件" else "生成文件")
                }
            }

            if (selectedDataSets.isEmpty()) {
                Text(
                    text = "还没有选择任何内容",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            } else if (!hasRows) {
                Text(
                    text = "当前范围没有数据，换个范围试试",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // ====================== 结果 ======================
            when (val state = uiState) {
                is ExportUiState.Done -> ExportResultCard(
                    result = state.result,
                    onSave = { saveLauncher.launch(state.result.fileName) },
                    onShare = { shareFile(context, state.result) }
                )

                is ExportUiState.Failed -> Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                else -> Unit
            }

            Text(
                text = "提示：导出的上课/缴费记录包含已删除学生、教师的历史数据，姓名按原记录显示。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * 单条可勾选的数据集
 */
@Composable
private fun ExportOptionRow(
    dataSet: ExportDataSet,
    checked: Boolean,
    count: Int,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp)
        ) {
            Text(
                text = dataSet.label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = dataSet.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text(
            text = "$count 条",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 生成结果卡片：文件名、条数、另存 / 分享
 */
@Composable
private fun ExportResultCard(
    result: ExportResult,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "文件已生成",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = result.fileName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = "${result.sheetCount} 个工作表 ｜ ${result.rowCount} 条数据 ｜ ${fileSizeText(result)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("另存到本地")
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("分享")
                }
            }
        }
    }
}

/**
 * 文件大小展示：小于 1KB 按 B，小于 1MB 按 KB
 */
private fun fileSizeText(result: ExportResult): String {
    val bytes = result.file.length()
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1024f / 1024f)
    }
}

/**
 * 分享缓存目录里的导出文件（走 FileProvider，不需要存储权限）
 */
private fun shareFile(context: Context, result: ExportResult) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            result.file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = ExportViewModel.MIME_XLSX
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${context.getString(com.ark.lessonrecord.R.string.app_name)}导出数据")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享导出文件"))
    }.onFailure {
        Toast.makeText(context, "分享失败：${it.message ?: "未知错误"}", Toast.LENGTH_SHORT).show()
    }
}