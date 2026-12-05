package com.ark.lessonrecord.utils

import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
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

/**
 * 今天本地零点的毫秒时间戳，用于新增记录时的默认日期
 */
fun todayLocalDayStart(): Long {
    return LocalDate.now()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}

/**
 * 本地日期零点时间戳 → DatePicker 需要的 UTC 零点毫秒
 * DatePicker 内部按 UTC 计算日期，直接传本地时间戳会选错日期
 */
fun localDayStartToUtcDayMillis(localTs: Long): Long {
    return Instant.ofEpochMilli(localTs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()
}

/**
 * DatePicker 选中的 UTC 零点毫秒 → 本地日期零点时间戳，用于入库
 */
fun utcDayMillisToLocalDayStart(utcMillis: Long): Long {
    return Instant.ofEpochMilli(utcMillis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}