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

fun formatTime(timeMs: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(timeMs))
}


val sdf = SimpleDateFormat("yyyy‑MM‑dd HH:mm", Locale.getDefault())
fun formatTimeStamp(ts: Long): String {
    return sdf.format(Date(ts))
}