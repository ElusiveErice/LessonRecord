package com.ark.lessonrecord.ui.screens.teacher

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 教师列表项：教师信息 + 累计上课课时
 * @param teacher 教师实体
 * @param totalLessonCount 该教师累计上课课时
 */
data class TeacherListItem(
    val teacher: Teacher,
    val totalLessonCount: Float
)

/**
 * 教师模块自己的ViewModel，只负责教师相关的数据与操作
 */
class TeacherViewModel(private val repo: LessonRepository) : ViewModel() {

    // 正常教师列表 + 累计上课课时
    val uiTeacherList = combine(
        repo.allActiveTeachers,
        repo.teacherLessonStats
    ) { teachers, stats ->
        val statMap = stats.associate { it.teacherId to it.totalLesson }
        teachers.map { teacher ->
            TeacherListItem(
                teacher = teacher,
                totalLessonCount = statMap[teacher.id] ?: 0f
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // 回收站：已被软删除的教师
    val deletedTeacherList = repo.allTeacherIncludeDeleted
        .map { list -> list.filter { it.isDeleted } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addTeacher(teacher: Teacher) {
        viewModelScope.launch { repo.addTeacher(teacher) }
    }

    /**
     * 读取单个教师（编辑页预填用），没有则返回 null
     */
    suspend fun findTeacher(id: Long): Teacher? = repo.getTeacherById(id).first()

    fun updateTeacher(teacher: Teacher) {
        viewModelScope.launch { repo.updateTeacher(teacher) }
    }

    fun softDeleteTeacher(id: Long) {
        viewModelScope.launch { repo.softDeleteTeacher(id) }
    }

    fun restoreTeacher(id: Long) {
        viewModelScope.launch { repo.restoreTeacher(id) }
    }

    fun physicalDeleteTeacher(teacher: Teacher) {
        viewModelScope.launch {
            // 教师可能还有上课记录，外键约束下会删不掉，这里兜住异常给出提示
            runCatching { repo.physicalDeleteTeacher(teacher) }
                .onFailure { _message.value = "【${teacher.name}】还有上课记录，无法彻底删除" }
        }
    }

    // 一次性提示（Snackbar 用），取走后置空
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }
}

/**
 * 构造教师模块的ViewModel
 */
@Composable
fun getTeacherVm(): TeacherViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TeacherViewModel(container.repository) as T
        }
    })
}