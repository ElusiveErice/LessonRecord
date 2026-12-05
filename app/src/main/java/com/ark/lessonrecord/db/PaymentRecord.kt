package com.ark.lessonrecord.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 缴费记录表
 * 资金流水，不做软删除
 * @param id 主键自增id
 * @param studentId 关联学生id
 * @param payLessonCount 本次缴费对应的预缴课时
 * @param payDate 缴费日期时间戳
 * @param amount 本次实收金额（元），可空：老数据或用户没填时为 null
 * @param remark 备注信息（转账说明、预缴备注等，可选）
 */
@Entity(
    tableName = "payment_record",
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    // studentId 上建索引，避免父表增删改时全表扫描，同时加速按学生查流水
    indices = [Index(value = ["studentId"])]
)
data class PaymentRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val payLessonCount: Float,
    val payDate: Long,
    val amount: Double? = null,
    val remark: String? = null
)