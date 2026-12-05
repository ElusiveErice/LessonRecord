package com.ark.lessonrecord.ui.screens.manage

import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher

/**
 * 管理页学生列表项：学生信息 + 剩余课时
 * @param student 学生实体
 * @param remainLessonCount 剩余课时 = 累计缴费 - 累计消耗，可能为负（超课时）
 */
data class StudentListItem(
    val student: Student,
    val remainLessonCount: Float
)

/**
 * 管理页教师列表项：教师信息 + 累计上课课时
 * @param teacher 教师实体
 * @param totalLessonCount 该教师累计上课课时
 */
data class TeacherListItem(
    val teacher: Teacher,
    val totalLessonCount: Float
)