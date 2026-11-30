package com.ark.lessonrecord.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 上课记录表
 * 流水记录，不做软删除
 * @param id 主键自增id
 * @param studentId 关联学生id
 * @param teacherId 关联教师id
 * @param lessonDate 上课日期时间戳
 * @param subject 本次上课科目
 * @param lessonCount 本次课时数量，支持小数如1.5
 */
@Entity(
    tableName = "lesson_record",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = Teacher::class,
            parentColumns = ["id"],
            childColumns = ["teacherId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ], indices = [
        Index(value = ["teacherId"]),
        Index(value = ["studentId"])
    ]
)
data class LessonRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val teacherId: Long,
    val lessonDate: Long,
    val subject: String,
    val lessonCount: Float
)