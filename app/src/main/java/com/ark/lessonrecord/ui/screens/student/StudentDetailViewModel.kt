package com.ark.lessonrecord.ui.screens.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.screens.lesson.LessonRecordWithNames
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * 学生详情页UI状态
 * @param student 学生实体，加载中为null
 * @param payTotal 累计缴费课时
 * @param consumeTotal 累计消耗课时
 * @param remain 剩余课时 = 缴费 - 消耗
 * @param payments 该学生缴费流水，按时间倒序
 * @param lessons 该学生上课流水（带教师姓名），按时间倒序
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

    val uiState: StateFlow<StudentDetailUiState> = combine(
        repository.getStudentById(studentId),
        repository.getStudentLessonStat(studentId),
        repository.getPaymentsByStudent(studentId),
        repository.getLessonsByStudent(studentId),
        repository.allTeacherIncludeDeleted
    ) { student, stat, payments, lessons, teachers ->
        val teacherMap = teachers.associateBy { it.id }
        StudentDetailUiState(
            student = student,
            payTotal = stat.first,
            consumeTotal = stat.second,
            remain = stat.third,
            payments = payments,
            lessons = lessons.map { record: LessonRecord ->
                LessonRecordWithNames(
                    record = record,
                    studentName = student?.name ?: "不存在",
                    teacherName = teacherMap[record.teacherId]?.name ?: "不存在"
                )
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudentDetailUiState()
    )
}