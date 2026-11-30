package com.ark.lessonrecord.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 教师表
 * 仅教师表开启软删除
 * @param id 主键自增id
 * @param name 教师姓名（必填）
 * @param gender 性别（男/女，必填）
 * @param subject 授课科目，多科逗号分隔，例：物理,数学（必填）
 * @param contact 联系方式（可选）
 * @param isDeleted 软删除标记：false正常，true已删除
 */
@Entity(tableName = "teacher")
data class Teacher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: String,
    val subject: String,
    val contact: String? = null,
    val isDeleted: Boolean = false
)