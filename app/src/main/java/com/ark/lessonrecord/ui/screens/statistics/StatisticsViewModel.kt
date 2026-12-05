package com.ark.lessonrecord.ui.screens.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.StudentLessonStat
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId

/**
 * 统计时间范围（以自然月为界，本月即本月 1 号至今）
 */
enum class StatRange(val label: String, val months: Int) {
    THIS_MONTH("本月", 1),
    LAST_3("近 3 个月", 3),
    LAST_6("近 6 个月", 6),
    ALL("全部", 0)
}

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
 * 统计数据页的界面状态
 */
data class StatisticsUiState(
    val range: StatRange = StatRange.THIS_MONTH,
    val lessonHours: Float = 0f,
    val lessonTimes: Int = 0,
    val payHours: Float = 0f,
    val payTimes: Int = 0,
    val studentCount: Int = 0,
    val teacherCount: Int = 0,
    val trend: List<MonthBar> = emptyList(),
    val studentRanking: List<RankItem> = emptyList(),
    val teacherRanking: List<RankItem> = emptyList(),
    val lowBalance: List<LowBalanceItem> = emptyList()
) {
    /** 净变化：缴费课时 - 上课课时 */
    val netHours: Float get() = payHours - lessonHours

    /** 当前范围里有没有任何记录 */
    val hasData: Boolean get() = lessonTimes > 0 || payTimes > 0
}

/**
 * 统计数据页的 ViewModel
 */
class StatisticsViewModel(
    private val repository: LessonRepository
) : ViewModel() {

    private val zone: ZoneId = ZoneId.systemDefault()

    private val rangeFlow = MutableStateFlow(StatRange.THIS_MONTH)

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

    val uiState: StateFlow<StatisticsUiState> = combine(rangeFlow, rawFlow) { range, raw ->
        buildState(range, raw)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatisticsUiState()
    )

    /**
     * 切换统计范围
     */
    fun selectRange(range: StatRange) {
        rangeFlow.value = range
    }

    // ====================== 状态计算 ======================

    private fun buildState(range: StatRange, raw: RawData): StatisticsUiState {
        val start = rangeStart(range)

        val lessonsInRange = raw.lessons.filter { it.lessonDate >= start }
        val paymentsInRange = raw.payments.filter { it.payDate >= start }

        val studentMap = raw.students.associateBy { it.id }
        val teacherMap = raw.teachers.associateBy { it.id }

        val lessonHours = lessonsInRange.sumOf { it.lessonCount.toDouble() }.toFloat()
        val payHours = paymentsInRange.sumOf { it.payLessonCount.toDouble() }.toFloat()

        return StatisticsUiState(
            range = range,
            lessonHours = lessonHours,
            lessonTimes = lessonsInRange.size,
            payHours = payHours,
            payTimes = paymentsInRange.size,
            studentCount = lessonsInRange.map { it.studentId }.distinct().size,
            teacherCount = lessonsInRange.map { it.teacherId }.distinct().size,
            trend = buildTrend(raw),
            studentRanking = rankBy(
                lessons = lessonsInRange,
                nameOf = { studentMap[it]?.name ?: "已删除学生" },
                idOf = { it.studentId }
            ),
            teacherRanking = rankBy(
                lessons = lessonsInRange,
                nameOf = { teacherMap[it]?.name ?: "已删除教师" },
                idOf = { it.teacherId }
            ),
            lowBalance = buildLowBalance(raw)
        )
    }

    /**
     * 范围内的起始时间戳（本地自然月 1 号零点），"全部"取最小
     */
    private fun rangeStart(range: StatRange): Long {
        if (range == StatRange.ALL) return Long.MIN_VALUE
        val firstOfThisMonth = LocalDate.now().withDayOfMonth(1)
        val startMonth = firstOfThisMonth.minusMonths((range.months - 1).toLong())
        return startMonth.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    /**
     * 近 6 个月逐月的上课/缴费课时
     * 这块固定看 6 个月，不跟随上方范围切换，方便看走势
     */
    private fun buildTrend(raw: RawData): List<MonthBar> {
        val firstOfThisMonth = LocalDate.now().withDayOfMonth(1)
        return (5 downTo 0).map { offset ->
            val month = firstOfThisMonth.minusMonths(offset.toLong())
            val start = month.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = month.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()
            MonthBar(
                label = "${month.monthValue}月",
                lessonHours = raw.lessons
                    .filter { it.lessonDate >= start && it.lessonDate < end }
                    .sumOf { it.lessonCount.toDouble() }.toFloat(),
                payHours = raw.payments
                    .filter { it.payDate >= start && it.payDate < end }
                    .sumOf { it.payLessonCount.toDouble() }.toFloat()
            )
        }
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
     */
    private fun buildLowBalance(raw: RawData): List<LowBalanceItem> {
        val remainMap = raw.stats.associateBy { it.studentId }
        return raw.students
            .filter { !it.isDeleted }
            .map { LowBalanceItem(it.name, remainMap[it.id]?.remainLesson ?: 0f) }
            .filter { it.remain <= 2f }
            .sortedBy { it.remain }
    }
}

/**
 * 构造统计数据页的 ViewModel
 */
@Composable
fun getStatisticsVm(): StatisticsViewModel {
    val appContext = LocalContext.current.applicationContext
    val db = AppDatabase.getInstance(appContext)
    val repo = LessonRepository(
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        lessonRecordDao = db.lessonRecordDao(),
        paymentRecordDao = db.paymentRecordDao()
    )
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(repository = repo) as T
        }
    })
}