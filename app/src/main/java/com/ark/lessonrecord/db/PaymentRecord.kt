package com.ark.lessonrecord.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 缴费记录表
 * 资金流水，不做软删除
 * @param id 主键自增id
 * @param studentId 关联学生id
 * @param payLessonCount 本次缴费对应的预缴课时
 * @param payDate 缴费日期时间戳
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
    ]
)
data class PaymentRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val payLessonCount: Float,
    val payDate: Long,
    val remark: String? = null
)