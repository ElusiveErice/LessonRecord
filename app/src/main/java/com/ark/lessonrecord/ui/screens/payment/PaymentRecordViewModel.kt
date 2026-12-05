package com.ark.lessonrecord.ui.screens.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * 缴费记录页面的ViewModel
 */
class PaymentRecordViewModel(
    private val repository: LessonRepository
) : ViewModel() {

    /**
     * 正常学生列表，缴费时只能选未删除的学生
     */
    val activeStudentsFlow: Flow<List<Student>> = repository.allActiveStudents

    /**
     * 缴费列表 + 学生姓名，按缴费日期倒序（DAO已排序）
     * 学生用含软删除的列表做映射，保证历史记录还能显示原姓名
     */
    val uiPaymentListState = combine(
        repository.allPayments,
        repository.allStudentIncludeDeleted
    ) { payments, students ->
        val stuMap = students.associateBy { it.id }
        payments.map { pay ->
            PaymentRecordWithName(
                payment = pay,
                studentName = stuMap[pay.studentId]?.name ?: "不存在"
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /**
     * 新增缴费记录，插入完成后再回调，避免页面提前退出导致数据没落库
     */
    fun insertPayment(payment: PaymentRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addPayment(payment)
            onDone()
        }
    }

    /**
     * 删除缴费记录（物理删除，用于录错纠错）
     */
    fun deletePayment(payment: PaymentRecord) {
        viewModelScope.launch {
            repository.deletePayment(payment)
        }
    }

    // ====================== 本月汇总 ======================
    private val zone: ZoneId = ZoneId.systemDefault()
    private val thisMonth: LocalDate = LocalDate.now().withDayOfMonth(1)

    /** 本月第一天零点 */
    private val monthStart: Long =
        thisMonth.atStartOfDay(zone).toInstant().toEpochMilli()

    /** 下月第一天零点 */
    private val nextMonthStart: Long =
        thisMonth.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()

    private val monthLabel: String = "${thisMonth.year}年${thisMonth.monthValue}月"

    /**
     * 本月预缴课时合计与笔数
     */
    val monthSummaryState = uiPaymentListState
        .map { list ->
            val monthList = list.filter {
                it.payment.payDate >= monthStart && it.payment.payDate < nextMonthStart
            }
            PaymentMonthSummary(
                monthLabel = monthLabel,
                totalLesson = monthList.sumOf { it.payment.payLessonCount.toDouble() }.toFloat(),
                recordCount = monthList.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PaymentMonthSummary(
                monthLabel = monthLabel,
                totalLesson = 0f,
                recordCount = 0
            )
        )
}