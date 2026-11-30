package com.ark.lessonrecord.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository

class StudentViewModel(
    private val repository: LessonRepository
) : ViewModel() {

    val activeStudents = repository.allActiveStudents
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addStudent(student: Student) {
        viewModelScope.launch {
            repository.addStudent(student)
        }
    }

    fun softDeleteStudent(studentId: Long) {
        viewModelScope.launch {
            repository.softDeleteStudent(studentId)
        }
    }

    fun getStudentLessonStat(sid: Long) = repository.getStudentLessonStat(sid)
    fun getStudentInfo(sid: Long): Flow<Student?> = repository.getStudentInfo(sid)
    fun getPaymentList(sid: Long): Flow<List<PaymentRecord>> = repository.getPaymentList(sid)
    fun getLessonList(sid: Long): Flow<List<LessonRecord>> = repository.getLessonList(sid)
}

// 工厂，方便注入repository
class StudentViewModelFactory(
    private val repository: LessonRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudentViewModel::class.java)) {
            return StudentViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}