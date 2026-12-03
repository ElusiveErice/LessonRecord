package com.ark.lessonrecord.ui.screens.lesson

import com.ark.lessonrecord.db.LessonRecord

/**
 * UI展示DTO：上课记录附带学生、教师姓名
 * 仅用于上课记录列表页面，不是数据库表实体
 */
data class LessonRecordWithNames(
    val record: LessonRecord,
    val studentName: String,
    val teacherName: String
)