package com.ark.lessonrecord.ui.screens.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.PaymentRecord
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
 * 学生详情页UI状态
 * @param student 学生实体，加载中为null
 * @param payTotal 累计缴费课时（全部时间，不跟筛选）
 * @param consumeTotal 累计消耗课时（全部时间，不跟筛选）
 * @param remain 剩余课时 = 缴费 - 消耗
 * @param payments 该学生缴费流水（已按缴费流水筛选），按时间倒序
 * @param lessons 该学生上课流水（已按上课流水筛选，带教师姓名），按时间倒序
 */
data class StudentDetailUiState(
    val student: Student? = null,
    val payTotal: Float = 0f,
    val consumeTotal: Float = 0f,
    val remain: Float = 0f,
    val payments: List<PaymentRecord> = emptyList(),
    val lessons: List<LessonRecordWithNames> = emptyList()
)

class StudentDetailViewModel(
    private val repository: LessonRepository,
    private val studentId: Long
) : ViewModel() {

    // ====================== 两条流水各自的筛选 ======================
    // 学生详情页学生已经固定，所以筛选只保留期间（上课流水再加教师）
    private val paymentFilterFlow = MutableStateFlow(RangeFilter())
    private val lessonFilterFlow = MutableStateFlow(RangeFilter())

    val paymentFilter: StateFlow<RangeFilter> = paymentFilterFlow.asStateFlow()
    val lessonFilter: StateFlow<RangeFilter> = lessonFilterFlow.asStateFlow()

    /** 上课流水的教师候选（只服务筛选，用未删除的教师） */
    val activeTeachersFlow: Flow<List<Teacher>> = repository.allActiveTeachers

    fun setPaymentFilter(newFilter: RangeFilter) {
        paymentFilterFlow.value = newFilter
    }

    fun clearPaymentFilter() {
        paymentFilterFlow.value = RangeFilter()
    }

    fun setLessonFilter(newFilter: RangeFilter) {
        lessonFilterFlow.value = newFilter
    }

    fun clearLessonFilter() {
        lessonFilterFlow.value = RangeFilter()
    }

    /**
     * 原始数据：学生、统计、缴费流水、上课流水、教师姓名表
     */
    private data class RawDetail(
        val student: Student?,
        val payTotal: Float,
        val consumeTotal: Float,
        val remain: Float,
        val payments: List<PaymentRecord>,
        val lessons: List<LessonRecord>,
        val teachers: Map<Long, Teacher>
    )

    private val rawFlow: Flow<RawDetail> = combine(
        repository.getStudentById(studentId),
        repository.getStudentLessonStat(studentId),
        repository.getPaymentsByStudent(studentId),
        repository.getLessonsByStudent(studentId),
        repository.allTeacherIncludeDeleted
    ) { student, stat, payments, lessons, teachers ->
        RawDetail(
            student = student,
            payTotal = stat.first,
            consumeTotal = stat.second,
            remain = stat.third,
            payments = payments,
            lessons = lessons,
            teachers = teachers.associateBy { it.id }
        )
    }

    val uiState: StateFlow<StudentDetailUiState> = combine(
        rawFlow,
        paymentFilterFlow,
        lessonFilterFlow
    ) { raw, paymentFilter, lessonFilter ->
        StudentDetailUiState(
            student = raw.student,
            payTotal = raw.payTotal,
            consumeTotal = raw.consumeTotal,
            remain = raw.remain,
            payments = raw.payments.filter { paymentFilter.contains(it.payDate) },
            lessons = raw.lessons
                .filter { record ->
                    lessonFilter.contains(record.lessonDate) &&
                            (lessonFilter.teacherId == null || record.teacherId == lessonFilter.teacherId)
                }
                .map { record ->
                    LessonRecordWithNames(
                        record = record,
                        studentName = raw.student?.name ?: "不存在",
                        teacherName = raw.teachers[record.teacherId]?.name ?: "不存在"
                    )
                }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudentDetailUiState()
    )
}