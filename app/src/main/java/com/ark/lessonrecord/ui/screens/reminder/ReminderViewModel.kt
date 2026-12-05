package com.ark.lessonrecord.ui.screens.reminder

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.rememberAppContainer
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId

/**
 * 需要提醒的学生
 * @param id 学生id
 * @param name 姓名
 * @param remain 剩余课时，负数表示已欠课时
 * @param lastLessonDate 最近一次上课日期，null 表示还没上过课
 */
data class ReminderStudent(
    val id: Long,
    val name: String,
    val remain: Float,
    val lastLessonDate: Long?
) {
    /** 距上次上课多少天，从未上过课返回 null */
    fun idleDays(now: Long = System.currentTimeMillis()): Long? {
        val last = lastLessonDate ?: return null
        val lastDay = Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        return today.toEpochDay() - lastDay.toEpochDay()
    }
}

/**
 * 提醒页状态
 * @param lowBalanceThreshold 剩余课时 ≤ 该值算课时不足
 * @param idleDays 超过该天数没上课算久未上课
 */
data class ReminderUiState(
    val lowBalanceThreshold: Float = AppPrefs.DEFAULT_LOW_BALANCE,
    val idleDays: Int = AppPrefs.DEFAULT_IDLE_DAYS,
    val lowBalance: List<ReminderStudent> = emptyList(),
    val idle: List<ReminderStudent> = emptyList()
) {
    /** 需要关注的学生人数（同一学生只算一次） */
    val attentionCount: Int
        get() = (lowBalance.map { it.id } + idle.map { it.id }).distinct().size
}

/**
 * 提醒的聚合逻辑：在读学生 + 剩余课时 + 最近上课日期
 */
class ReminderViewModel(
    context: Context,
    repository: LessonRepository
) : ViewModel() {

    private val appContext = context.applicationContext
    private val repo = repository

    // 两个阈值放在 StateFlow 里，改完立即重算
    private val lowBalanceFlow = MutableStateFlow(AppPrefs.lowBalanceThreshold(appContext))
    private val idleDaysFlow = MutableStateFlow(AppPrefs.idleDays(appContext))

    private val thresholdsFlow = combine(lowBalanceFlow, idleDaysFlow) { low, days ->
        low to days
    }

    val uiState: StateFlow<ReminderUiState> = combine(
        repo.allActiveStudents,
        repo.studentLessonStats,
        repo.allLessons,
        thresholdsFlow
    ) { students, stats, lessons, thresholds ->
        val (lowThreshold, idleDayLimit) = thresholds
        val remainMap = stats.associate { it.studentId to it.remainLesson }
        // 每个学生最近一次上课时间
        val lastLessonMap = lessons
            .groupBy { it.studentId }
            .mapValues { (_, list) -> list.maxOf { it.lessonDate } }

        val base = students.map { student ->
            ReminderStudent(
                id = student.id,
                name = student.name,
                remain = remainMap[student.id] ?: 0f,
                lastLessonDate = lastLessonMap[student.id]
            )
        }

        val lowBalance = base
            .filter { it.remain <= lowThreshold }
            .sortedWith(compareBy({ it.remain }, { it.name }))

        val idle = base
            .filter { item ->
                val days = item.idleDays()
                // 从没上过课的也算需要跟进
                days == null || days >= idleDayLimit
            }
            .sortedWith(
                compareBy(
                    { it.lastLessonDate ?: Long.MIN_VALUE },
                    { it.name }
                )
            )

        ReminderUiState(
            lowBalanceThreshold = lowThreshold,
            idleDays = idleDayLimit,
            lowBalance = lowBalance,
            idle = idle
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReminderUiState(
            lowBalanceThreshold = AppPrefs.lowBalanceThreshold(appContext),
            idleDays = AppPrefs.idleDays(appContext)
        )
    )

    /** 修改课时不足阈值（剩余 ≤ value 提醒） */
    fun setLowBalanceThreshold(value: Float) {
        val safe = value.coerceAtLeast(0f)
        lowBalanceFlow.value = safe
        AppPrefs.setLowBalanceThreshold(appContext, safe)
    }

    /** 修改久未上课天数 */
    fun setIdleDays(value: Int) {
        val safe = value.coerceIn(1, 365)
        idleDaysFlow.value = safe
        AppPrefs.setIdleDays(appContext, safe)
    }
}

/**
 * 构造提醒页 ViewModel
 */
@Composable
fun getReminderVm(): ReminderViewModel {
    val container = rememberAppContainer()
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReminderViewModel(container.appContext, container.repository) as T
        }
    })
}