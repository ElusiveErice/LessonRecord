package com.ark.lessonrecord.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.AppContainer
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 数据清理的可选范围
 */
enum class ClearTarget(val label: String, val confirmText: String) {
    LESSONS("清空上课记录", "所有上课记录会被删除，学生的剩余课时会随之变化。"),
    PAYMENTS("清空缴费记录", "所有缴费记录会被删除，学生的累计缴费课时会清零。"),
    ALL("清空全部数据", "学生、教师、上课和缴费记录会全部删除，回收站里的也会删掉。")
}

/**
 * 设置页状态
 * @param defaultLessonCount 新增上课记录默认课时
 * @param defaultSubject 新增上课记录默认科目，null 为不预填
 * @param darkMode AppPrefs.DARK_MODE_SYSTEM / DARK_MODE_DARK
 */
data class SettingsUiState(
    val defaultLessonCount: Float = AppPrefs.DEFAULT_LESSON_COUNT,
    val defaultSubject: String? = null,
    val darkMode: Int = AppPrefs.DARK_MODE_SYSTEM,
    val lessonCount: Int = 0,
    val paymentCount: Int = 0,
    val studentCount: Int = 0,
    val teacherCount: Int = 0
) {
    /** 是否强制深色（开关的选中态） */
    val forceDark: Boolean get() = darkMode == AppPrefs.DARK_MODE_DARK

    /** 默认科目的展示文案 */
    val defaultSubjectText: String get() = defaultSubject ?: "不预填"
}

/**
 * 设置页逻辑：读写偏好 + 数据清理 + 诊断信息用的记录条数
 */
class SettingsViewModel(
    private val container: AppContainer,
    private val repo: LessonRepository
) : ViewModel() {

    private val appContext = container.appContext

    // 偏好项集中放一个流，改完立即反映到界面
    private data class PrefSnapshot(
        val defaultLessonCount: Float,
        val defaultSubject: String?,
        val darkMode: Int
    )

    private val prefFlow = MutableStateFlow(
        PrefSnapshot(
            defaultLessonCount = AppPrefs.defaultLessonCount(appContext),
            defaultSubject = AppPrefs.defaultSubject(appContext),
            darkMode = container.darkMode.value
        )
    )

    private val _clearing = MutableStateFlow(false)
    val clearing: StateFlow<Boolean> = _clearing.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        prefFlow,
        repo.allLessons,
        repo.allPayments,
        repo.allStudentIncludeDeleted,
        repo.allTeacherIncludeDeleted
    ) { pref, lessons, payments, students, teachers ->
        SettingsUiState(
            defaultLessonCount = pref.defaultLessonCount,
            defaultSubject = pref.defaultSubject,
            darkMode = pref.darkMode,
            lessonCount = lessons.size,
            paymentCount = payments.size,
            studentCount = students.size,
            teacherCount = teachers.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(
            defaultLessonCount = AppPrefs.defaultLessonCount(appContext),
            defaultSubject = AppPrefs.defaultSubject(appContext),
            darkMode = container.darkMode.value
        )
    )

    /** 修改默认课时 */
    fun setDefaultLessonCount(value: Float) {
        AppPrefs.setDefaultLessonCount(appContext, value)
        prefFlow.value = prefFlow.value.copy(defaultLessonCount = value)
    }

    /** 修改默认科目，传 null 表示不预填 */
    fun setDefaultSubject(value: String?) {
        AppPrefs.setDefaultSubject(appContext, value)
        prefFlow.value = prefFlow.value.copy(defaultSubject = value)
    }

    /** 深色模式开关：开 = 始终深色，关 = 跟随系统 */
    fun setForceDark(enabled: Boolean) {
        val mode = if (enabled) AppPrefs.DARK_MODE_DARK else AppPrefs.DARK_MODE_SYSTEM
        container.setDarkMode(mode)
        prefFlow.value = prefFlow.value.copy(darkMode = mode)
    }

    /**
     * 清空数据，完成后回调（界面用来弹提示）
     */
    fun clear(target: ClearTarget, onDone: (Boolean) -> Unit) {
        if (_clearing.value) return
        viewModelScope.launch {
            _clearing.value = true
            val ok = runCatching {
                when (target) {
                    ClearTarget.LESSONS -> repo.clearLessons()
                    ClearTarget.PAYMENTS -> repo.clearPayments()
                    ClearTarget.ALL -> repo.clearAllData()
                }
            }.isSuccess
            _clearing.value = false
            onDone(ok)
        }
    }
}

/**
 * 构造设置页 ViewModel
 */
@Composable
fun getSettingsVm(): SettingsViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(container, container.repository) as T
        }
    })
}