package com.ark.lessonrecord.ui.screens.teacher

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.RangeFilter
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordWithNames
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * 教师在某个学生身上的课时
 */
data class TeacherStudentHour(
    val name: String,
    val hours: Float,
    val times: Int
)

/**
 * 教师详情页UI状态
 * @param teacher 教师实体，加载中为null
 * @param totalLesson 累计上课课时（全部时间，不跟筛选）
 * @param lessons 当前筛选下的上课流水（带学生姓名），按时间倒序
 * @param studentHours 当前筛选下按学生汇总的课时，从多到少
 */
data class TeacherDetailUiState(
    val teacher: Teacher? = null,
    val totalLesson: Float = 0f,
    val lessons: List<LessonRecordWithNames> = emptyList(),
    val studentHours: List<TeacherStudentHour> = emptyList()
)

class TeacherDetailViewModel(
    private val repository: LessonRepository,
    private val teacherId: Long
) : ViewModel() {

    // 教师已固定，筛选只需期间 +（可选）学生
    private val filterFlow = MutableStateFlow(RangeFilter())

    val filter: StateFlow<RangeFilter> = filterFlow.asStateFlow()

    /** 学生候选（只用于筛选） */
    val activeStudentsFlow: Flow<List<Student>> = repository.allActiveStudents

    fun setFilter(newFilter: RangeFilter) {
        filterFlow.value = newFilter
    }

    fun clearFilter() {
        filterFlow.value = RangeFilter()
    }

    private data class RawDetail(
        val teacher: Teacher?,
        val totalLesson: Float,
        val lessons: List<LessonRecord>,
        val students: Map<Long, Student>
    )

    private val rawFlow: Flow<RawDetail> = combine(
        repository.getTeacherById(teacherId),
        repository.teacherLessonStats,
        repository.getLessonsByTeacher(teacherId),
        repository.allStudentIncludeDeleted
    ) { teacher, stats, lessons, students ->
        RawDetail(
            teacher = teacher,
            totalLesson = stats.firstOrNull { it.teacherId == teacherId }?.totalLesson ?: 0f,
            lessons = lessons,
            students = students.associateBy { it.id }
        )
    }

    val uiState: StateFlow<TeacherDetailUiState> = combine(rawFlow, filterFlow) { raw, filter ->
        val teacherName = raw.teacher?.name ?: "不存在"
        val filtered = raw.lessons
            .filter { record ->
                filter.contains(record.lessonDate) &&
                        (filter.studentId == null || record.studentId == filter.studentId)
            }

        TeacherDetailUiState(
            teacher = raw.teacher,
            totalLesson = raw.totalLesson,
            lessons = filtered
                .sortedByDescending { it.lessonDate }
                .map { record ->
                    LessonRecordWithNames(
                        record = record,
                        studentName = raw.students[record.studentId]?.name ?: "已删除学生",
                        teacherName = teacherName
                    )
                },
            studentHours = filtered
                .groupBy { it.studentId }
                .map { (studentId, list) ->
                    TeacherStudentHour(
                        name = raw.students[studentId]?.name ?: "已删除学生",
                        hours = list.sumOf { it.lessonCount.toDouble() }.toFloat(),
                        times = list.size
                    )
                }
                .sortedWith(compareByDescending<TeacherStudentHour> { it.hours }.thenBy { it.name })
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TeacherDetailUiState()
    )
}

/**
 * 构造教师详情页ViewModel，按教师id做key，切换教师时不会复用旧实例
 */
@Composable
fun getTeacherDetailVm(teacherId: Long): TeacherDetailViewModel {
    val appContext = LocalContext.current.applicationContext
    val db = AppDatabase.getInstance(appContext)
    val repo = LessonRepository(
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        lessonRecordDao = db.lessonRecordDao(),
        paymentRecordDao = db.paymentRecordDao()
    )
    return viewModel(
        key = "teacher_detail_$teacherId",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TeacherDetailViewModel(repository = repo, teacherId = teacherId) as T
            }
        }
    )
}