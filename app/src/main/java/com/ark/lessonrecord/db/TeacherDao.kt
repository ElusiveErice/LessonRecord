package com.ark.lessonrecord.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 教师DAO
 */
@Dao
interface TeacherDao {
    /**
     * 查询正常教师（过滤软删除）
     */
    @Query("SELECT * FROM teacher WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllActiveTeacher(): Flow<List<Teacher>>

    /**
     * 查询全部教师（包含已软删除，后台恢复）
     */
    @Query("SELECT * FROM teacher ORDER BY name ASC")
    fun getAllTeacherIncludeDeleted(): Flow<List<Teacher>>

    /**
     * 根据id查询单个教师
     */
    @Query("SELECT * FROM teacher WHERE id = :teacherId")
    fun getTeacherById(teacherId: Long): Flow<Teacher?>

    /**
     * 新增教师
     */
    @Insert
    suspend fun insert(teacher: Teacher)

    /**
     * 更新教师信息
     */
    @Update
    suspend fun update(teacher: Teacher)

    /**
     * 软删除教师：标记isDeleted=true
     */
    @Query("UPDATE teacher SET isDeleted = 1 WHERE id = :teacherId")
    suspend fun softDeleteTeacher(teacherId: Long)

    /**
     * 恢复已软删除教师
     */
    @Query("UPDATE teacher SET isDeleted = 0 WHERE id = :teacherId")
    suspend fun restoreTeacher(teacherId: Long)

    /**
     * 批量统计所有教师的累计上课课时，无记录按0算
     */
    @Query(
        """
        SELECT t.id AS teacherId, IFNULL(SUM(l.lessonCount), 0) AS totalLesson
        FROM teacher t
        LEFT JOIN lesson_record l ON l.teacherId = t.id
        GROUP BY t.id
        """
    )
    fun getTeacherLessonStats(): Flow<List<TeacherLessonStat>>

    /**
     * 物理删除教师（清理备份用）
     */
    @Delete
    suspend fun physicalDeleteTeacher(teacher: Teacher)
}