package com.ark.lessonrecord.ui.screens.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.RangeFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LessonRecordViewModel(
    private val repository: LessonRepository
) : ViewModel() {

    private val allLessonRecordsFlow: Flow<List<LessonRecord>> = repository.allLessons
    val allStudentIncludeDeleted: Flow<List<Student>> = repository.allStudentIncludeDeleted
    val allTeacherIncludeDeleted: Flow<List<Teacher>> = repository.allTeacherIncludeDeleted
    val activeStudentsFlow: Flow<List<Student>> = repository.allActiveStudents
    val activeTeachersFlow: Flow<List<Teacher>> = repository.allActiveTeachers

    // ====================== 列表筛选 ======================
    private val filterFlow = MutableStateFlow(RangeFilter())

    /** 当前筛选条件，页面用来显示摘要 */
    val filter: StateFlow<RangeFilter> = filterFlow.asStateFlow()

    /** 更新筛选条件 */
    fun setFilter(newFilter: RangeFilter) {
        filterFlow.value = newFilter
    }

    /** 清空筛选 */
    fun clearFilter() {
        filterFlow.value = RangeFilter()
    }

    val uiRecordListState = combine(
        allLessonRecordsFlow,
        allStudentIncludeDeleted,
        allTeacherIncludeDeleted,
        filterFlow
    ) { records, students, teachers, filter ->
        val stuMap = students.associateBy { it.id }
        val teaMap = teachers.associateBy { it.id }
        records
            .asSequence()
            .filter { filter.contains(it.lessonDate) }
            .filter { filter.studentId == null || it.studentId == filter.studentId }
            .filter { filter.teacherId == null || it.teacherId == filter.teacherId }
            .map { rec ->
                LessonRecordWithNames(
                    record = rec,
                    studentName = stuMap[rec.studentId]?.name ?: "不存在",
                    teacherName = teaMap[rec.teacherId]?.name ?: "不存在"
                )
            }
            .toList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun getLessonById(id: Long): Flow<LessonRecord?> {
        return repository.getLessonById(id)
    }

    fun updateLesson(record: LessonRecord) {
        viewModelScope.launch {
            repository.updateLesson(record)
        }
    }

    fun deleteLesson(item: LessonRecord) {
        viewModelScope.launch {
            repository.deleteLesson(item)
        }
    }

    fun insertLesson(record: LessonRecord) {
        viewModelScope.launch {
            repository.addLesson(record)
        }
    }
}