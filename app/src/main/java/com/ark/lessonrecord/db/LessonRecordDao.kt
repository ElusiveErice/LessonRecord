package com.ark.lessonrecord.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 上课记录DAO
 * 流水记录无软删除
 */
@Dao
interface LessonRecordDao {
    /**
     * 查询全部上课记录，按上课时间倒序
     */
    @Query("SELECT * FROM lesson_record ORDER BY lessonDate DESC")
    fun getAllRecords(): Flow<List<LessonRecord>>

    /**
     * 根据学生id查询该学生所有上课记录
     */
    @Query("SELECT * FROM lesson_record WHERE studentId = :sid ORDER BY lessonDate DESC")
    fun getRecordsByStudent(sid: Long): Flow<List<LessonRecord>>

    /**
     * 根据教师id查询该教师所有上课记录
     */
    @Query("SELECT * FROM lesson_record WHERE teacherId = :tid ORDER BY lessonDate DESC")
    fun getRecordsByTeacher(tid: Long): Flow<List<LessonRecord>>

    /**
     * 按时间段查询上课记录
     */
    @Query("SELECT * FROM lesson_record WHERE lessonDate BETWEEN :startTs AND :endTs ORDER BY lessonDate DESC")
    fun getRecordsByRange(startTs: Long, endTs: Long): Flow<List<LessonRecord>>

    /**
     * 根据id查询单条上课记录
     */
    @Query("SELECT * FROM lesson_record WHERE id = :recordId")
    fun getRecordById(recordId: Long): Flow<LessonRecord?>

    /**
     * 新增上课记录
     */
    @Insert
    suspend fun insert(record: LessonRecord)

    /**
     * 修改上课记录
     */
    @Update
    suspend fun update(record: LessonRecord)

    /**
     * 物理删除上课记录（谨慎使用，流水删除后对账丢失）
     */
    @Delete
    suspend fun deleteRecord(record: LessonRecord)

    /**
     * 统计指定学生【累计消耗课时】
     * @param sid 学生ID
     * @return 总消耗课时，无记录返回null
     */
    @Query("SELECT SUM(lessonCount) FROM lesson_record WHERE studentId = :sid")
    fun sumConsumeLessonByStudent(sid: Long): Flow<Float?>
}