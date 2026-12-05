package com.ark.lessonrecord.ui.screens.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.StudentLessonStat
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.FilterPeriod
import com.ark.lessonrecord.ui.components.RangeFilter
import com.ark.lessonrecord.ui.components.dayEndInclusive
import com.ark.lessonrecord.rememberAppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId

/**
 * 趋势图里的一根月柱
 */
data class MonthBar(
    val label: String,
    val lessonHours: Float,
    val payHours: Float
)

/**
 * 排行榜条目
 */
data class RankItem(
    val name: String,
    val hours: Float,
    val times: Int
)

/**
 * 课时预警条目
 */
data class LowBalanceItem(
    val name: String,
    val remain: Float
)

/**
 * 按科目分布的一行
 * @param share 占该期间上课课时的比例 0~1
 */
data class SubjectItem(
    val name: String,
    val hours: Float,
    val times: Int,
    val share: Float
)

/**
 * 统计数据页的界面状态
 */
data class StatisticsUiState(
    val filter: RangeFilter = RangeFilter(period = FilterPeriod.THIS_MONTH),
    val lessonHours: Float = 0f,
    val lessonTimes: Int = 0,
    val payHours: Float = 0f,
    val payTimes: Int = 0,
    // 期间内缴费金额合计；有金额的笔数单独记，方便提示「其中 N 笔未填金额」
    val income: Double = 0.0,
    val incomeTimes: Int = 0,
    val studentCount: Int = 0,
    val teacherCount: Int = 0,
    val trend: List<MonthBar> = emptyList(),
    val subjectDistribution: List<SubjectItem> = emptyList(),
    val studentRanking: List<RankItem> = emptyList(),
    val teacherRanking: List<RankItem> = emptyList(),
    val lowBalance: List<LowBalanceItem> = emptyList(),
    // 上一周期的三项指标，用于算环比
    val prevLessonHours: Float = 0f,
    val prevPayHours: Float = 0f,
    val prevIncome: Double = 0.0,
    // 按本期平均单价折算的课时消耗金额，用于和收入对比
    val avgPricePerLesson: Double? = null,
    val consumedAmount: Double = 0.0,
    // 剩余课时为负（已欠课时）的学生
    val arrears: List<LowBalanceItem> = emptyList()
) {
    /** 净变化：缴费课时 - 上课课时 */
    val netHours: Float get() = payHours - lessonHours

    /** 当前条件里有没有任何记录 */
    val hasData: Boolean get() = lessonTimes > 0 || payTimes > 0

    /** 上期有没有可比数据，没有就不显示环比 */
    val hasPrev: Boolean get() = prevLessonHours > 0f || prevPayHours > 0f || prevIncome > 0.0

    /** 上课课时环比，null 表示上期为 0 无法比较 */
    val lessonRatio: Float?
        get() = if (prevLessonHours > 0f) (lessonHours - prevLessonHours) / prevLessonHours else null

    /** 缴费课时环比 */
    val payRatio: Float?
        get() = if (prevPayHours > 0f) (payHours - prevPayHours) / prevPayHours else null

    /** 收入环比 */
    val incomeRatio: Float?
        get() = if (prevIncome > 0.0) ((income - prevIncome) / prevIncome).toFloat() else null

    /** 收入减消耗折算，估算的净收入 */
    val netAmount: Double get() = income - consumedAmount
}

/**
 * 统计数据页的 ViewModel
 */
class StatisticsViewModel(
    private val repository: LessonRepository
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    // ====================== 筛选条件 ======================
    // 默认看本月，和进入页面时的直觉一致
    private val filterFlow = MutableStateFlow(RangeFilter(period = FilterPeriod.THIS_MONTH))

    /** 学生/教师候选列表，供筛选面板使用 */
    val activeStudentsFlow: kotlinx.coroutines.flow.Flow<List<Student>> = repository.allActiveStudents
    val activeTeachersFlow: kotlinx.coroutines.flow.Flow<List<Teacher>> = repository.allActiveTeachers

    /** 当前筛选条件 */
    val filter: StateFlow<RangeFilter> = filterFlow.asStateFlow()

    fun setFilter(newFilter: RangeFilter) {
        filterFlow.value = newFilter
    }

    fun clearFilter() {
        filterFlow.value = RangeFilter(period = FilterPeriod.ALL)
    }

    /**
     * 一次性打包五路数据源，供状态计算使用
     */
    private data class RawData(
        val lessons: List<LessonRecord>,
        val payments: List<PaymentRecord>,
        val students: List<Student>,
        val teachers: List<Teacher>,
        val stats: List<StudentLessonStat>
    )

    private val rawFlow = combine(
        repository.allLessons,
        repository.allPayments,
        repository.allStudentIncludeDeleted,
        repository.allTeacherIncludeDeleted,
        repository.studentLessonStats
    ) { lessons, payments, students, teachers, stats ->
        RawData(
            lessons = lessons,
            payments = payments,
            students = students,
            teachers = teachers,
            stats = stats
        )
    }

    val uiState: StateFlow<StatisticsUiState> = combine(filterFlow, rawFlow) { filter, raw ->
        buildState(filter, raw)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatisticsUiState()
    )

    // ====================== 状态计算 ======================

    private fun buildState(filter: RangeFilter, raw: RawData): StatisticsUiState {
        // 上课记录吃期间 + 学生 + 教师三个条件
        val lessons = raw.lessons.filter { record ->
            filter.contains(record.lessonDate) &&
                    (filter.studentId == null || record.studentId == filter.studentId) &&
                    (filter.teacherId == null || record.teacherId == filter.teacherId)
        }
        // 缴费记录只有学生维度，没有教师
        val payments = raw.payments.filter { payment ->
            filter.contains(payment.payDate) &&
                    (filter.studentId == null || payment.studentId == filter.studentId)
        }

        val studentMap = raw.students.associateBy { it.id }
        val teacherMap = raw.teachers.associateBy { it.id }

        // 上一周期的同口径数据，用来算环比
        val prev = previousRange(filter)
        val prevLessons = if (prev == null) emptyList() else raw.lessons.filter { record ->
            record.lessonDate >= prev.first && record.lessonDate < prev.second &&
                    (filter.studentId == null || record.studentId == filter.studentId) &&
                    (filter.teacherId == null || record.teacherId == filter.teacherId)
        }
        val prevPayments = if (prev == null) emptyList() else raw.payments.filter { payment ->
            payment.payDate >= prev.first && payment.payDate < prev.second &&
                    (filter.studentId == null || payment.studentId == filter.studentId)
        }

        // 平均单价：本期填了金额的缴费里，总金额 / 总课时
        val pricedPayments = payments.filter { it.amount != null }
        val pricedLessons = pricedPayments.sumOf { it.payLessonCount.toDouble() }
        val avgPrice = if (pricedLessons > 0.0) {
            pricedPayments.sumOf { it.amount ?: 0.0 } / pricedLessons
        } else {
            null
        }
        val lessonHours = lessons.sumOf { it.lessonCount.toDouble() }.toFloat()

        return StatisticsUiState(
            filter = filter,
            lessonHours = lessonHours,
            lessonTimes = lessons.size,
            payHours = payments.sumOf { it.payLessonCount.toDouble() }.toFloat(),
            payTimes = payments.size,
            income = payments.sumOf { it.amount ?: 0.0 },
            incomeTimes = payments.count { it.amount != null },
            studentCount = lessons.map { it.studentId }.distinct().size,
            teacherCount = lessons.map { it.teacherId }.distinct().size,
            trend = buildTrend(raw, filter),
            subjectDistribution = buildSubjectDistribution(lessons),
            studentRanking = rankBy(
                lessons = lessons,
                nameOf = { studentMap[it]?.name ?: "已删除学生" },
                idOf = { it.studentId }
            ),
            teacherRanking = rankBy(
                lessons = lessons,
                nameOf = { teacherMap[it]?.name ?: "已删除教师" },
                idOf = { it.teacherId }
            ),
            lowBalance = buildLowBalance(raw),
            prevLessonHours = prevLessons.sumOf { it.lessonCount.toDouble() }.toFloat(),
            prevPayHours = prevPayments.sumOf { it.payLessonCount.toDouble() }.toFloat(),
            prevIncome = prevPayments.sumOf { it.amount ?: 0.0 },
            avgPricePerLesson = avgPrice,
            consumedAmount = avgPrice?.let { it * lessonHours } ?: 0.0,
            arrears = buildArrears(raw)
        )
    }

    /**
     * 上一个等长周期的 [起始, 结束)，没有可比的上期时返回 null
     * 「全部」没有上期；自定义按当前区间长度往前推一段
     */
    private fun previousRange(filter: RangeFilter): Pair<Long, Long>? {
        val zone = ZoneId.systemDefault()
        return when (filter.period) {
            FilterPeriod.ALL -> null

            FilterPeriod.CUSTOM -> {
                val start = filter.customStart ?: return null
                val endExclusive = filter.customEnd
                    ?.let { dayEndInclusive(it) + 1 }
                    ?: (start + DEFAULT_CUSTOM_LENGTH)
                val length = endExclusive - start
                if (length <= 0L) null else (start - length) to start
            }

            else -> {
                val firstOfRange = LocalDate.now().withDayOfMonth(1)
                    .minusMonths((filter.period.months - 1).toLong())
                val prevStart = firstOfRange
                    .minusMonths(filter.period.months.toLong())
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                val currentStart = firstOfRange
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                prevStart to currentStart
            }
        }
    }

    /**
     * 近 6 个月逐月的上课/缴费课时
     * 固定在最近 6 个月，只跟随学生/教师条件，不跟随期间，方便看走势
     */
    private fun buildTrend(raw: RawData, filter: RangeFilter): List<MonthBar> {
        val lessons = raw.lessons.filter { record ->
            (filter.studentId == null || record.studentId == filter.studentId) &&
                    (filter.teacherId == null || record.teacherId == filter.teacherId)
        }
        val payments = raw.payments.filter { payment ->
            filter.studentId == null || payment.studentId == filter.studentId
        }

        val firstOfThisMonth = LocalDate.now().withDayOfMonth(1)
        return (5 downTo 0).map { offset ->
            val month = firstOfThisMonth.minusMonths(offset.toLong())
            val start = month.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = month.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
            MonthBar(
                label = "${month.monthValue}月",
                lessonHours = lessons
                    .filter { it.lessonDate >= start && it.lessonDate < end }
                    .sumOf { it.lessonCount.toDouble() }.toFloat(),
                payHours = payments
                    .filter { it.payDate >= start && it.payDate < end }
                    .sumOf { it.payLessonCount.toDouble() }.toFloat()
            )
        }
    }

    /**
     * 按科目汇总上课课时与次数，按课时从多到少
     * 科目存在每条上课记录上，这里做一次汇总维度
     */
    private fun buildSubjectDistribution(lessons: List<LessonRecord>): List<SubjectItem> {
        val total = lessons.sumOf { it.lessonCount.toDouble() }.toFloat()
        return lessons
            .groupBy { it.subject.ifBlank { SUBJECT_UNKNOWN } }
            .map { (subject, list) ->
                val hours = list.sumOf { it.lessonCount.toDouble() }.toFloat()
                SubjectItem(
                    name = subject,
                    hours = hours,
                    times = list.size,
                    share = if (total > 0f) hours / total else 0f
                )
            }
            .sortedWith(compareByDescending<SubjectItem> { it.hours }.thenBy { it.name })
            .take(SUBJECT_LIMIT)
    }

    /**
     * 按学生/教师汇总课时，取前 5
     */
    private fun rankBy(
        lessons: List<LessonRecord>,
        idOf: (LessonRecord) -> Long,
        nameOf: (Long) -> String
    ): List<RankItem> {
        return lessons
            .groupBy(idOf)
            .map { (id, list) ->
                RankItem(
                    name = nameOf(id),
                    hours = list.sumOf { it.lessonCount.toDouble() }.toFloat(),
                    times = list.size
                )
            }
            .sortedWith(compareByDescending<RankItem> { it.hours }.thenBy { it.name })
            .take(5)
    }

    /**
     * 课时预警：在读学生里剩余课时 ≤ 2 的，按剩余课时从少到多
     * 这个是当前状态，不跟筛选走
     */
    private fun buildLowBalance(raw: RawData): List<LowBalanceItem> {
        val remainMap = raw.stats.associateBy { it.studentId }
        return raw.students
            .filter { !it.isDeleted }
            .map { LowBalanceItem(it.name, remainMap[it.id]?.remainLesson ?: 0f) }
            .filter { it.remain <= 2f }
            .sortedBy { it.remain }
    }

    /**
     * 欠课时名单：在读学生里剩余课时为负的，欠得多的排前面
     * 同样是当前状态，不跟筛选走
     */
    private fun buildArrears(raw: RawData): List<LowBalanceItem> {
        val remainMap = raw.stats.associateBy { it.studentId }
        return raw.students
            .filter { !it.isDeleted }
            .map { LowBalanceItem(it.name, remainMap[it.id]?.remainLesson ?: 0f) }
            .filter { it.remain < 0f }
            .sortedBy { it.remain }
            .take(ARREARS_LIMIT)
    }

    private companion object {
        /** 科目为空时的兜底名称 */
        const val SUBJECT_UNKNOWN = "未填写科目"

        /** 科目分布最多展示的条数 */
        const val SUBJECT_LIMIT = 8

        /** 欠课时名单最多展示的条数 */
        const val ARREARS_LIMIT = 10

        /** 自定义区间没填结束日期时，按 30 天估算上期长度 */
        const val DEFAULT_CUSTOM_LENGTH = 30L * 24 * 60 * 60 * 1000
    }
}

/**
 * 构造统计数据页的 ViewModel
 */
@Composable
fun getStatisticsVm(): StatisticsViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(repository = container.repository) as T
        }
    })
}