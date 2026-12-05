package com.ark.lessonrecord.ui.screens.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManageViewModel(private val repo: LessonRepository) : ViewModel() {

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

    // -------- 学生操作 --------
    fun addStudent(student: Student) {
        viewModelScope.launch { repo.addStudent(student) }
    }

    fun updateStudent(student: Student) {
        viewModelScope.launch { repo.updateStudent(student) }
    }

    fun softDeleteStudent(id: Long) {
        viewModelScope.launch { repo.softDeleteStudent(id) }
    }

    fun restoreStudent(id: Long) {
        viewModelScope.launch { repo.restoreStudent(id) }
    }

    // -------- 教师操作 --------
    fun addTeacher(teacher: Teacher) {
        viewModelScope.launch { repo.addTeacher(teacher) }
    }

    fun updateTeacher(teacher: Teacher) {
        viewModelScope.launch { repo.updateTeacher(teacher) }
    }

    fun softDeleteTeacher(id: Long) {
        viewModelScope.launch { repo.softDeleteTeacher(id) }
    }

    fun restoreTeacher(id: Long) {
        viewModelScope.launch { repo.restoreTeacher(id) }
    }
}