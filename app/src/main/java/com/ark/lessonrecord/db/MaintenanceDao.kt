package com.ark.lessonrecord.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

/**
 * 维护类操作：只给「数据清理」用，不参与业务查询
 * 单独放一个 DAO，避免把清库这种危险方法塞进业务 DAO 里被误用
 */
@Dao
interface MaintenanceDao {

    /** 清空全部缴费记录 */
    @Query("DELETE FROM payment_record")
    suspend fun clearPayments()

    /** 清空全部上课记录 */
    @Query("DELETE FROM lesson_record")
    suspend fun clearLessons()

    /** 清空全部学生（含回收站里的） */
    @Query("DELETE FROM student")
    suspend fun clearStudents()

    /** 清空全部教师（含回收站里的） */
    @Query("DELETE FROM teacher")
    suspend fun clearTeachers()

    /**
     * 清空所有业务数据
     * 顺序不能变：lesson_record / payment_record 的外键是 NO_ACTION，
     * 先删记录再删学生教师，否则会撞外键约束
     */
    @Transaction
    suspend fun clearAll() {
        clearPayments()
        clearLessons()
        clearStudents()
        clearTeachers()
    }
}