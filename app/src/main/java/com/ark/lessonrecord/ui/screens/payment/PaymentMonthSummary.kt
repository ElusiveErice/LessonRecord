package com.ark.lessonrecord.ui.screens.payment

/**
 * 缴费列表顶部的本月汇总
 * @param monthLabel 月份展示文案，例：2026年12月
 * @param totalLesson 本月预缴课时合计
 * @param recordCount 本月缴费笔数
 */
data class PaymentMonthSummary(
    val monthLabel: String,
    val totalLesson: Float,
    val recordCount: Int
)