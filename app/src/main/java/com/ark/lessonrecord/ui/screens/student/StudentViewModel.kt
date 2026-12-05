package com.ark.lessonrecord.ui.screens.student

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.db.Student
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
 * 学生列表项：学生信息 + 剩余课时
 * @param student 学生实体
 * @param remainLessonCount 剩余课时 = 累计缴费 - 累计消耗，可能为负（超课时）
 */
data class StudentListItem(
    val student: Student,
    val remainLessonCount: Float
)

/**
 * 学生模块自己的ViewModel，只负责学生相关的数据与操作
 */
class StudentViewModel(private val repo: LessonRepository) : ViewModel() {

    // 正常学生列表 + 剩余课时
    val uiStudentList = combine(
        repo.allActiveStudents,
        repo.studentLessonStats
    ) { students, stats ->
        val statMap = stats.associate { it.studentId to it.remainLesson }
        students.map { student ->
            StudentListItem(
                student = student,
                remainLessonCount = statMap[student.id] ?: 0f
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // 回收站：已被软删除的学生
    val deletedStudentList = repo.allStudentIncludeDeleted
        .map { list -> list.filter { it.isDeleted } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addStudent(student: Student) {
        viewModelScope.launch { repo.addStudent(student) }
    }

    /**
     * 读取单个学生（编辑页预填用），没有则返回 null
     */
    suspend fun findStudent(id: Long): Student? = repo.getStudentById(id).first()

    fun updateStudent(student: Student) {
        viewModelScope.launch { repo.updateStudent(student) }
    }

    fun softDeleteStudent(id: Long) {
        viewModelScope.launch { repo.softDeleteStudent(id) }
    }

    fun restoreStudent(id: Long) {
        viewModelScope.launch { repo.restoreStudent(id) }
    }

    fun physicalDeleteStudent(student: Student) {
        viewModelScope.launch {
            // 学生可能还有上课/缴费记录，外键约束下会删不掉，这里兜住异常给出提示
            runCatching { repo.physicalDeleteStudent(student) }
                .onFailure { _message.value = "【${student.name}】还有上课或缴费记录，无法彻底删除" }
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
 * 构造学生模块的ViewModel
 */
@Composable
fun getStudentVm(): StudentViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentViewModel(container.repository) as T
        }
    })
}