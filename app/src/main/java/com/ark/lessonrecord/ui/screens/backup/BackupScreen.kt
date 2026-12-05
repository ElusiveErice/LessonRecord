package com.ark.lessonrecord.ui.screens.backup

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.MainActivity
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.utils.BackupManager

/**
 * 备份与恢复页
 * 备份 = 把整份数据库文件另存到用户选定位置；
 * 恢复 = 选一个备份文件覆盖当前数据库，随后重启应用
 */
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = getBackupVm()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var pendingRestoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showRestoreTip by remember { mutableStateOf(false) }

    val working = uiState is BackupUiState.Working

    // 备份：用户选保存位置
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BackupManager.BACKUP_MIME)
    ) { uri ->
        if (uri != null) viewModel.backup(uri)
    }

    // 恢复：用户选备份文件
    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreTip = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "备份与恢复", onBack = onBack) }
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
                text = "备份会把整份数据库（学生、教师、上课与缴费记录）导出成一个 .db 文件，" +
                    "建议定期保存到网盘或电脑。恢复会覆盖当前全部数据。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "备份", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "生成一份当前数据的快照文件，包含全部记录。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Button(
                        onClick = { saveLauncher.launch(BackupManager.suggestFileName()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        enabled = !working
                    ) {
                        Text("导出备份文件")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "恢复", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "恢复会用备份文件覆盖当前所有数据，且无法撤销。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    OutlinedButton(
                        onClick = { openLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        enabled = !working
                    ) {
                        Text("从备份文件恢复")
                    }
                }
            }

            when (val state = uiState) {
                is BackupUiState.Working -> Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "正在处理…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is BackupUiState.BackupDone -> Text(
                    text = "备份完成，已保存 ${formatBytes(viewModel.lastBackupBytes)} 的数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                is BackupUiState.RestoreDone -> Text(
                    text = "恢复完成，请重启应用让数据生效",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                is BackupUiState.Failed -> Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                else -> Unit
            }

            if (uiState is BackupUiState.RestoreDone) {
                Button(
                    onClick = { restartApp(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("重启应用")
                }
            }
        }
    }

    // 恢复前的二次确认
    if (showRestoreTip) {
        AlertDialog(
            onDismissRequest = {
                showRestoreTip = false
                pendingRestoreUri = null
            },
            title = { Text("确认恢复") },
            text = { Text("当前所有学生、教师、上课和缴费记录都会被备份文件覆盖，且不能撤销。确定继续吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreTip = false
                    val uri = pendingRestoreUri
                    pendingRestoreUri = null
                    if (uri != null) viewModel.restore(uri)
                }) {
                    Text("覆盖恢复", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreTip = false
                    pendingRestoreUri = null
                }) {
                    Text("取消")
                }
            }
        )
    }
}

/**
 * 重启到主界面：清掉当前任务栈，重新建一个 MainActivity，让新的数据库实例生效
 */
private fun restartApp(context: Context) {
    runCatching {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
        (context as? Activity)?.finish()
    }.onFailure {
        Toast.makeText(context, "重启失败，请手动结束应用后重新打开", Toast.LENGTH_LONG).show()
    }
}

/**
 * 字节数转可读大小
 */
private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1024f / 1024f)
    }
}