package com.ark.lessonrecord.db

/**
 * 学生课时统计投影（查询结果，不是实体表）
 * 剩余课时 = 累计缴费课时 - 累计消耗课时
 * @param studentId 学生id
 * @param remainLesson 剩余课时
 */
data class StudentLessonStat(
    val studentId: Long,
    val remainLesson: Float
)

/**
 * 教师课时统计投影（查询结果，不是实体表）
 * @param teacherId 教师id
 * @param totalLesson 该教师累计上课课时
 */
data class TeacherLessonStat(
    val teacherId: Long,
    val totalLesson: Float
)