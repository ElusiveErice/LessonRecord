package com.ark.lessonrecord.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 筛选期间：四个常用快捷区间 + 自定义
 * @param months 快捷区间覆盖的月数，1 表示本月（含本月），0 表示不限
 */
enum class FilterPeriod(val label: String, val months: Int) {
    THIS_MONTH("本月", 1),
    LAST_3("近 3 个月", 3),
    LAST_6("近 6 个月", 6),
    ALL("全部", 0),
    CUSTOM("自定义", -1)
}

/**
 * 列表页与统计页共用的筛选条件
 * @param period 期间
 * @param customStart 自定义开始日期（本地零点时间戳）
 * @param customEnd 自定义结束日期（本地零点时间戳，含当天）
 * @param studentId 指定学生，null 为全部
 * @param teacherId 指定教师，null 为全部
 */
data class RangeFilter(
    val period: FilterPeriod = FilterPeriod.ALL,
    val customStart: Long? = null,
    val customEnd: Long? = null,
    val studentId: Long? = null,
    val teacherId: Long? = null
) {
    /** 起始时间戳，null 表示不限 */
    val startMillis: Long?
        get() = when (period) {
            FilterPeriod.ALL -> null
            FilterPeriod.CUSTOM -> customStart
            else -> {
                val zone = ZoneId.systemDefault()
                LocalDate.now().withDayOfMonth(1)
                    .minusMonths((period.months - 1).toLong())
                    .atStartOfDay(zone).toInstant().toEpochMilli()
            }
        }

    /** 结束时间戳（含当天 23:59:59.999），null 表示不限 */
    val endMillis: Long?
        get() = if (period == FilterPeriod.CUSTOM) customEnd?.let { dayEndInclusive(it) } else null

    /** 某个时间戳是否落在期间内 */
    fun contains(timestamp: Long): Boolean {
        val start = startMillis
        val end = endMillis
        return (start == null || timestamp >= start) && (end == null || timestamp <= end)
    }

    val hasStudent: Boolean get() = studentId != null

    val hasTeacher: Boolean get() = teacherId != null

    /** 是否有任何条件生效 */
    val isActive: Boolean get() = period != FilterPeriod.ALL || hasStudent || hasTeacher

    /**
     * 期间的文字描述，用于筛选摘要和区块标题
     */
    fun periodLabel(): String = when (period) {
        FilterPeriod.CUSTOM -> {
            val start = customStart
            val end = customEnd
            when {
                start != null && end != null -> "${monthDayText(start)} - ${monthDayText(end)}"
                start != null -> "${monthDayText(start)} 起"
                end != null -> "截至 ${monthDayText(end)}"
                else -> "自定义"
            }
        }

        else -> period.label
    }
}

/**
 * 筛选摘要文字，用于筛选条与区块标题：期间 +（可选）学生 +（可选）教师
 * @param studentName 指定学生姓名，null 时回退为"指定学生"
 * @param teacherName 指定教师姓名，null 时回退为"指定教师"
 */
fun RangeFilter.summaryText(studentName: String?, teacherName: String?): String = buildString {
    append(periodLabel())
    studentId?.let { append(" · "); append(studentName ?: "指定学生") }
    teacherId?.let { append(" · 教师 "); append(teacherName ?: "指定教师") }
}

/**
 * 时间戳 → "12月6日"
 */
fun monthDayText(timestamp: Long): String {
    val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    return "${date.monthValue}月${date.dayOfMonth}日"
}

/**
 * 某天零点的下一个零点减 1 毫秒，用于把"结束日期"做成闭区间
 */
fun dayEndInclusive(dayStart: Long): Long {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(dayStart).atZone(zone).toLocalDate()
    return date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
}

/**
 * 本月 1 号零点的本地时间戳
 */
fun currentMonthStart(): Long {
    val zone = ZoneId.systemDefault()
    return LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
}