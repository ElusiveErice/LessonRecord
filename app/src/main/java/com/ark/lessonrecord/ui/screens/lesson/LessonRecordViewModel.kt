package com.ark.lessonrecord.ui.screens.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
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

    val uiRecordListState = combine(
        allLessonRecordsFlow,
        allStudentIncludeDeleted,
        allTeacherIncludeDeleted
    ) { records, students, teachers ->
        val stuMap = students.associateBy { it.id }
        val teaMap = teachers.associateBy { it.id }
        records.map { rec ->
            LessonRecordWithNames(
                record = rec,
                studentName = stuMap[rec.studentId]?.name ?: "不存在",
                teacherName = teaMap[rec.teacherId]?.name ?: "不存在"
            )
        }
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
