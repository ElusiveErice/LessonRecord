package com.ark.lessonrecord.ui.screens.payment

import com.ark.lessonrecord.db.PaymentRecord

/**
 * 缴费记录 + 学生姓名的展示模型
 * @param payment 缴费记录实体
 * @param studentName 学生姓名，学生不存在时为"不存在"
 */
data class PaymentRecordWithName(
    val payment: PaymentRecord,
    val studentName: String
)