package com.ark.lessonrecord.ui.screens.student

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
}

/**
 * 构造学生模块的ViewModel
 */
@Composable
fun getStudentVm(): StudentViewModel {
    val appContext = LocalContext.current.applicationContext
    val db = AppDatabase.getInstance(appContext)
    val repo = LessonRepository(
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        lessonRecordDao = db.lessonRecordDao(),
        paymentRecordDao = db.paymentRecordDao()
    )
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudentViewModel(repo) as T
        }
    })
}