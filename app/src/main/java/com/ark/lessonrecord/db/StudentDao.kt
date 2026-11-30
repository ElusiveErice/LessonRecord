package com.ark.lessonrecord.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 学生DAO
 */
@Dao
interface StudentDao {
    /**
     * 查询正常学生（过滤软删除），页面列表优先使用
     */
    @Query("SELECT * FROM student WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllActiveStudent(): Flow<List<Student>>

    /**
     * 查询全部学生（包含已软删除，用于后台恢复管理）
     */
    @Query("SELECT * FROM student ORDER BY name ASC")
    fun getAllStudentIncludeDeleted(): Flow<List<Student>>

    /**
     * 根据id查询单个学生
     */
    @Query("SELECT * FROM student WHERE id = :studentId")
    fun getStudentById(studentId: Long): Flow<Student?>

    /**
     * 新增学生
     */
    @Insert
    suspend fun insert(student: Student)

    /**
     * 更新学生信息
     */
    @Update
    suspend fun update(student: Student)

    /**
     * 软删除学生：标记isDeleted=true，不删除数据
     */
    @Query("UPDATE student SET isDeleted = 1 WHERE id = :studentId")
    suspend fun softDeleteStudent(studentId: Long)

    /**
     * 恢复已软删除的学生
     */
    @Query("UPDATE student SET isDeleted = 0 WHERE id = :studentId")
    suspend fun restoreStudent(studentId: Long)

    /**
     * 物理删除学生（仅备份清理时使用）
     */
    @Delete
    suspend fun physicalDeleteStudent(student: Student)
}