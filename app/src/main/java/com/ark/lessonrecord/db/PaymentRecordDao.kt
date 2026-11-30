package com.ark.lessonrecord.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 缴费记录DAO
 * 资金流水无软删除
 */
@Dao
interface PaymentRecordDao {
    /**
     * 查询全部缴费记录，按缴费时间倒序
     */
    @Query("SELECT * FROM payment_record ORDER BY payDate DESC")
    fun getAllPayments(): Flow<List<PaymentRecord>>

    /**
     * 根据学生id查询该学生全部缴费记录
     */
    @Query("SELECT * FROM payment_record WHERE studentId = :sid ORDER BY payDate DESC")
    fun getPaymentsByStudent(sid: Long): Flow<List<PaymentRecord>>

    /**
     * 按时间段查询缴费记录
     */
    @Query("SELECT * FROM payment_record WHERE payDate BETWEEN :startTs AND :endTs ORDER BY payDate DESC")
    fun getPaymentsByRange(startTs: Long, endTs: Long): Flow<List<PaymentRecord>>

    /**
     * 根据id查询单条缴费记录
     */
    @Query("SELECT * FROM payment_record WHERE id = :paymentId")
    fun getPaymentById(paymentId: Long): Flow<PaymentRecord?>

    /**
     * 新增缴费记录
     */
    @Insert
    suspend fun insert(payment: PaymentRecord)

    /**
     * 修改缴费记录
     */
    @Update
    suspend fun update(payment: PaymentRecord)

    /**
     * 物理删除缴费记录（谨慎使用）
     */
    @Delete
    suspend fun deletePayment(payment: PaymentRecord)

    /**
     * 统计指定学生【累计预缴缴费课时】
     * @param sid 学生ID
     * @return 总缴费课时，无记录返回null
     */
    @Query("SELECT SUM(payLessonCount) FROM payment_record WHERE studentId = :sid")
    fun sumPayLessonByStudent(sid: Long): Flow<Float?>
}