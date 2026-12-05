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
 * 将时间戳毫秒格式化为 yyyy-MM-dd，例：2026-12-04
 */
fun formatYearMonthDay(ts: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    return sdf.format(Date(ts))
}

/**
 * 将时间戳毫秒格式化为 MM-dd，例：12-04
 */
fun formatMonthDay(timestampMs: Long): String {
    val sdf = SimpleDateFormat("MM-dd", Locale.CHINA)
    return sdf.format(timestampMs)
}

/**
 * 格式化金额：保留两位小数但去掉无意义的 0，例：1200.0 → "1200"，88.50 → "88.5"
 */
fun formatAmount(amount: Double): String {
    val rounded = Math.round(amount * 100) / 100.0
    return if (rounded == Math.floor(rounded)) {
        rounded.toLong().toString()
    } else {
        rounded.toString()
    }
}

/**
 * 金额入库前回显到输入框：整数不带 ".0"，其余原样
 */
fun formatAmountInput(amount: Double): String = formatAmount(amount)

/**
 * 金额/课时类输入框过滤：只留数字和一个小数点，并限制小数位数
 * @param input 用户原始输入
 * @param maxDecimals 允许的小数位，课时传 1 位也够用，金额传 2 位
 */
fun filterDecimalInput(input: String, maxDecimals: Int): String {
    val sb = StringBuilder()
    var dotIndex = -1
    for (c in input) {
        when {
            c.isDigit() -> {
                if (dotIndex >= 0 && sb.length - dotIndex - 1 >= maxDecimals) continue
                sb.append(c)
            }

            c == '.' && dotIndex < 0 -> {
                if (maxDecimals <= 0) continue
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                dotIndex = sb.length - 1
            }
        }
    }
    return sb.toString()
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