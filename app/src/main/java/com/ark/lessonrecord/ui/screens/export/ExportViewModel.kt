package com.ark.lessonrecord.ui.screens.export

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.PaymentRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.components.RangeFilter
import com.ark.lessonrecord.utils.XlsxCell
import com.ark.lessonrecord.utils.XlsxSheet
import com.ark.lessonrecord.utils.XlsxWriter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 可导出的数据集
 * @param label 页面上显示的勾选标题
 * @param desc 页面上显示的副标题（说明这张表有哪些列）
 * @param sheetName 生成的 Excel 工作表名
 */
enum class ExportDataSet(val label: String, val desc: String, val sheetName: String) {
    STUDENT("学生数据", "姓名、性别、学校、联系方式、剩余课时", "学生"),
    TEACHER("教师数据", "姓名、性别、授课科目、联系方式、累计课时", "教师"),
    LESSON("上课记录", "日期、学生、教师、科目、课时", "上课记录"),
    PAYMENT("缴费记录", "日期、学生、预缴课时、备注", "缴费记录")
}

/**
 * 四类数据各自的行数，用于在页面上给用户一个预估
 */
data class ExportCounts(
    val student: Int = 0,
    val teacher: Int = 0,
    val lesson: Int = 0,
    val payment: Int = 0
) {
    fun of(dataSet: ExportDataSet): Int = when (dataSet) {
        ExportDataSet.STUDENT -> student
        ExportDataSet.TEACHER -> teacher
        ExportDataSet.LESSON -> lesson
        ExportDataSet.PAYMENT -> payment
    }
}

/**
 * 生成好待保存/分享的文件
 * @param file 位于应用缓存目录 exports/ 下
 */
data class ExportResult(
    val fileName: String,
    val file: File,
    val rowCount: Int,
    val sheetCount: Int
)

sealed interface ExportUiState {
    /** 还没生成过文件 */
    data object Idle : ExportUiState

    /** 正在生成 */
    data object Working : ExportUiState

    /** 生成成功，等待用户另存或分享 */
    data class Done(val result: ExportResult) : ExportUiState

    /** 生成失败 */
    data class Failed(val message: String) : ExportUiState
}

/**
 * 导出数据页的 ViewModel：取数、拼表、写文件
 */
class ExportViewModel(
    context: Context,
    private val repository: LessonRepository
) : ViewModel() {

    private val appContext: Context = context.applicationContext

    // ====================== 筛选条件（与列表页同一套） ======================
    private val filterFlow = MutableStateFlow(RangeFilter())

    /** 当前导出范围 */
    val filter: StateFlow<RangeFilter> = filterFlow.asStateFlow()

    /** 学生/教师候选列表，供筛选面板使用 */
    val activeStudentsFlow: Flow<List<Student>> = repository.allActiveStudents
    val activeTeachersFlow: Flow<List<Teacher>> = repository.allActiveTeachers

    fun setFilter(newFilter: RangeFilter) {
        filterFlow.value = newFilter
        // 范围变了，之前生成的文件已经对不上，回退到待导出状态
        if (_uiState.value is ExportUiState.Done) reset()
    }

    fun clearFilter() {
        setFilter(RangeFilter())
    }

    /** 四类数据的即时行数（跟随筛选范围） */
    val counts: StateFlow<ExportCounts> = combine(
        filterFlow,
        repository.allActiveStudents,
        repository.allActiveTeachers,
        repository.allLessons,
        repository.allPayments
    ) { filter, students, teachers, lessons, payments ->
        val filterStudentId = filter.studentId
        val filterTeacherId = filter.teacherId
        ExportCounts(
            student = if (filterStudentId == null) students.size else students.count { it.id == filterStudentId },
            teacher = if (filterTeacherId == null) teachers.size else teachers.count { it.id == filterTeacherId },
            lesson = lessons.count { it.matches(filter) },
            payment = payments.count { it.matches(filter) }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExportCounts()
    )

    private val _uiState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    /**
     * 按勾选的数据集生成 xlsx（每类一个工作表，写进一个文件）
     */
    fun export(dataSets: Set<ExportDataSet>) {
        if (_uiState.value is ExportUiState.Working) return
        if (dataSets.isEmpty()) {
            _uiState.value = ExportUiState.Failed("请至少选择一类要导出的数据")
            return
        }
        viewModelScope.launch {
            _uiState.value = ExportUiState.Working
            try {
                val sheets = buildSheets(dataSets, filterFlow.value)
                val fileName = buildFileName()
                val dir = File(appContext.cacheDir, EXPORT_DIR).apply { mkdirs() }
                // 每次导出前清掉旧文件，避免缓存目录堆积
                dir.listFiles()?.forEach { it.delete() }
                val file = File(dir, fileName)
                file.outputStream().use { out ->
                    XlsxWriter.write(out, sheets)
                }
                _uiState.value = ExportUiState.Done(
                    ExportResult(
                        fileName = fileName,
                        file = file,
                        rowCount = sheets.sumOf { it.rows.size },
                        sheetCount = sheets.size
                    )
                )
            } catch (e: Exception) {
                _uiState.value = ExportUiState.Failed("导出失败：${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    /**
     * 用户已把文件另存或分享完，回到待导出状态
     */
    fun reset() {
        _uiState.value = ExportUiState.Idle
    }

    // ====================== 取数 + 拼表 ======================

    /**
     * 按勾选的数据集拼工作表，全部按当前筛选范围取数
     * @param filter 列表页同一套条件：期间 +（可选）学生 +（可选）教师
     */
    private suspend fun buildSheets(
        dataSets: Set<ExportDataSet>,
        filter: RangeFilter
    ): List<XlsxSheet> {
        val sheets = mutableListOf<XlsxSheet>()

        if (ExportDataSet.STUDENT in dataSets) {
            val students = repository.allActiveStudents.first()
                .filter { filter.studentId == null || it.id == filter.studentId }
            val remainMap = repository.studentLessonStats.first().associateBy { it.studentId }
            sheets += XlsxSheet(
                name = ExportDataSet.STUDENT.sheetName,
                headers = listOf("姓名", "性别", "学校", "联系方式", "剩余课时"),
                rows = students.sortedBy { it.id }.map { student ->
                    listOf(
                        XlsxCell.Text(student.name),
                        XlsxCell.Text(student.gender),
                        XlsxCell.Text(student.school.orEmpty()),
                        XlsxCell.Text(student.contact.orEmpty()),
                        XlsxCell.Number((remainMap[student.id]?.remainLesson ?: 0f).toDouble())
                    )
                },
                columnWidths = listOf(14, 8, 22, 20, 12)
            )
        }

        if (ExportDataSet.TEACHER in dataSets) {
            val teachers = repository.allActiveTeachers.first()
                .filter { filter.teacherId == null || it.id == filter.teacherId }
            val totalMap = repository.teacherLessonStats.first().associateBy { it.teacherId }
            sheets += XlsxSheet(
                name = ExportDataSet.TEACHER.sheetName,
                headers = listOf("姓名", "性别", "授课科目", "联系方式", "累计课时"),
                rows = teachers.sortedBy { it.id }.map { teacher ->
                    listOf(
                        XlsxCell.Text(teacher.name),
                        XlsxCell.Text(teacher.gender),
                        XlsxCell.Text(teacher.subject),
                        XlsxCell.Text(teacher.contact.orEmpty()),
                        XlsxCell.Number((totalMap[teacher.id]?.totalLesson ?: 0f).toDouble())
                    )
                },
                columnWidths = listOf(14, 8, 22, 20, 12)
            )
        }

        if (ExportDataSet.LESSON in dataSets) {
            // 姓名映射用含软删除的列表，历史记录里的学生/教师已删除也能导出原姓名
            val students = repository.allStudentIncludeDeleted.first().associateBy { it.id }
            val teachers = repository.allTeacherIncludeDeleted.first().associateBy { it.id }
            val lessons = repository.allLessons.first().filter { it.matches(filter) }
            sheets += XlsxSheet(
                name = ExportDataSet.LESSON.sheetName,
                headers = listOf("上课日期", "学生", "教师", "科目", "课时"),
                rows = lessons.sortedBy { it.lessonDate }.map { record ->
                    listOf(
                        XlsxCell.Text(formatDate(record.lessonDate)),
                        XlsxCell.Text(students[record.studentId]?.name ?: "已删除学生"),
                        XlsxCell.Text(teachers[record.teacherId]?.name ?: "已删除教师"),
                        XlsxCell.Text(record.subject),
                        XlsxCell.Number(record.lessonCount.toDouble())
                    )
                },
                columnWidths = listOf(14, 14, 14, 14, 8)
            )
        }

        if (ExportDataSet.PAYMENT in dataSets) {
            val students = repository.allStudentIncludeDeleted.first().associateBy { it.id }
            val payments = repository.allPayments.first().filter { it.matches(filter) }
            sheets += XlsxSheet(
                name = ExportDataSet.PAYMENT.sheetName,
                headers = listOf("缴费日期", "学生", "预缴课时", "备注"),
                rows = payments.sortedBy { it.payDate }.map { payment ->
                    listOf(
                        XlsxCell.Text(formatDate(payment.payDate)),
                        XlsxCell.Text(students[payment.studentId]?.name ?: "已删除学生"),
                        XlsxCell.Number(payment.payLessonCount.toDouble()),
                        XlsxCell.Text(payment.remark.orEmpty())
                    )
                },
                columnWidths = listOf(14, 14, 12, 28)
            )
        }

        return sheets
    }

    /** 上课记录是否符合筛选范围 */
    private fun LessonRecord.matches(filter: RangeFilter): Boolean =
        filter.contains(lessonDate) &&
                (filter.studentId == null || studentId == filter.studentId) &&
                (filter.teacherId == null || teacherId == filter.teacherId)

    /** 缴费记录是否符合筛选范围（没有教师维度） */
    private fun PaymentRecord.matches(filter: RangeFilter): Boolean =
        filter.contains(payDate) &&
                (filter.studentId == null || studentId == filter.studentId)

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(timestamp))
    }

    /**
     * 文件名带上导出时间，方便多次导出后区分：课时记录_20261206_1530.xlsx
     */
    private fun buildFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())
        return "课时记录_$stamp.xlsx"
    }

    companion object {
        const val EXPORT_DIR = "exports"
        const val MIME_XLSX =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }
}

/**
 * 构造导出页的 ViewModel
 */
@Composable
fun getExportVm(): ExportViewModel {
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
            return ExportViewModel(context = appContext, repository = repo) as T
        }
    })
}