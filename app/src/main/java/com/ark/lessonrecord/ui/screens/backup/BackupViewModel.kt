package com.ark.lessonrecord.ui.screens.backup

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.AppContainer
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.utils.BackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 备份页的界面状态
 */
sealed interface BackupUiState {
    /** 还没操作过 */
    data object Idle : BackupUiState

    /** 正在读写文件 */
    data object Working : BackupUiState

    /** 备份成功，等待用户另存 */
    data object BackupDone : BackupUiState

    /** 恢复成功，需要重启应用让新库生效 */
    data object RestoreDone : BackupUiState

    /** 出错 */
    data class Failed(val message: String) : BackupUiState
}

/**
 * 备份与恢复的逻辑：真正的文件读写放到 IO 线程，界面只关心状态
 */
class BackupViewModel(
    context: Context,
    private val container: AppContainer
) : ViewModel() {

    private val appContext: Context = context.applicationContext

    private val _uiState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    /** 最近一次备份写出去的字节数，用于成功后显示大小 */
    var lastBackupBytes: Long = 0L
        private set

    fun reset() {
        _uiState.value = BackupUiState.Idle
    }

    /**
     * 导出备份到用户选定的 Uri
     */
    fun backup(uri: Uri) {
        if (_uiState.value is BackupUiState.Working) return
        viewModelScope.launch {
            _uiState.value = BackupUiState.Working
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.writeBackup(appContext, container.database, uri) }
            }
            result.onSuccess { bytes ->
                lastBackupBytes = bytes
                _uiState.value = BackupUiState.BackupDone
            }.onFailure { error ->
                _uiState.value = BackupUiState.Failed(
                    "备份失败：${error.message ?: error.javaClass.simpleName}"
                )
            }
        }
    }

    /**
     * 从用户选定的备份文件恢复
     */
    fun restore(uri: Uri) {
        if (_uiState.value is BackupUiState.Working) return
        viewModelScope.launch {
            _uiState.value = BackupUiState.Working
            val result = withContext(Dispatchers.IO) {
                runCatching { BackupManager.restore(appContext, container, uri) }
            }
            result.onSuccess {
                _uiState.value = BackupUiState.RestoreDone
            }.onFailure { error ->
                _uiState.value = BackupUiState.Failed(
                    "恢复失败：${error.message ?: error.javaClass.simpleName}"
                )
            }
        }
    }
}

/**
 * 构造备份页 ViewModel
 */
@Composable
fun getBackupVm(): BackupViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackupViewModel(container.appContext, container) as T
        }
    })
}