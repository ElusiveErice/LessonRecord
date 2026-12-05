package com.ark.lessonrecord.ui.screens.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.RangeFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    // ====================== 列表筛选 ======================
    private val filterFlow = MutableStateFlow(RangeFilter())

    /** 当前筛选条件 */
    val filter: StateFlow<RangeFilter> = filterFlow.asStateFlow()

    fun setFilter(newFilter: RangeFilter) {
        filterFlow.value = newFilter
    }

    fun clearFilter() {
        filterFlow.value = RangeFilter()
    }

    /**
     * 缴费列表 + 学生姓名，按缴费日期倒序（DAO已排序），不含筛选
     * 学生用含软删除的列表做映射，保证历史记录还能显示原姓名
     */
    private val allPaymentsWithName = combine(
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
    }

    /**
     * 按筛选条件过滤后的列表，供页面展示
     */
    val uiPaymentListState = combine(
        allPaymentsWithName,
        filterFlow
    ) { list, filter ->
        list.filter { item ->
            filter.contains(item.payment.payDate) &&
                    (filter.studentId == null || item.payment.studentId == filter.studentId)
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
     * 修改缴费记录，更新完成后再回调
     */
    fun updatePayment(payment: PaymentRecord, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updatePayment(payment)
            onDone()
        }
    }

    /**
     * 读取单条缴费记录（编辑页预填用），没有则返回 null
     */
    suspend fun findPayment(id: Long): PaymentRecord? = repository.getPaymentById(id).first()

    /**
     * 删除缴费记录（物理删除，用于录错纠错）
     */
    fun deletePayment(payment: PaymentRecord) {
        viewModelScope.launch {
            repository.deletePayment(payment)
        }
    }
}