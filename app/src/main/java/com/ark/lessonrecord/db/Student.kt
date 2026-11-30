package com.ark.lessonrecord.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 学生表
 * 仅学生表开启软删除
 * @param id 主键自增id
 * @param name 学生姓名（必填）
 * @param gender 性别（男/女，必填）
 * @param school 学校名称（可选）
 * @param contact 联系方式（可选）
 * @param isDeleted 软删除标记：false正常，true已删除
 */
@Entity(tableName = "student")
data class Student(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val gender: String,
    val school: String? = null,
    val contact: String? = null,
    val isDeleted: Boolean = false
)