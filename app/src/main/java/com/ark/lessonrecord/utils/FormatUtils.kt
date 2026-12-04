package com.ark.lessonrecord.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 格式化数字：5.0 → "5"，4.5 → "4.5"
 */
fun formatLessonNumber(num: Float): String {
    return if (num == num.toInt().toFloat()) {
        num.toInt().toString()
    } else {
        num.toString()
    }
}

/**
 * 将时间戳毫秒格式化为 yyyy-MM‑dd，例：2026-12‑04
 */
fun formatYearMonthDay(ts: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM‑dd", Locale.CHINA)
    return sdf.format(Date(ts))
}

/**
 * 将时间戳毫秒格式化为 MM‑dd，例：12‑04
 */
fun formatMonthDay(timestampMs: Long): String {
    val sdf = SimpleDateFormat("MM‑dd", Locale.CHINA)
    return sdf.format(timestampMs)
}