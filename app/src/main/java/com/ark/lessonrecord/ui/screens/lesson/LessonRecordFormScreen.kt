package com.ark.lessonrecord.ui.screens.lesson

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.CommonDropdownSelect
import com.ark.lessonrecord.ui.components.SubjectSelect
import com.ark.lessonrecord.ui.components.SubjectSelectMode
import com.ark.lessonrecord.utils.AppPrefs
import com.ark.lessonrecord.utils.formatLessonNumber
import com.ark.lessonrecord.utils.formatMonthDay
import com.ark.lessonrecord.utils.localDayStartToUtcDayMillis
import com.ark.lessonrecord.utils.todayLocalDayStart
import com.ark.lessonrecord.utils.utcDayMillisToLocalDayStart
import kotlinx.coroutines.flow.first

/**
 * 上课记录表单页：新增与编辑共用
 * 传 lessonId 为编辑（先读库里这条记录回显），不传为新增
 * @param lessonId 要编辑的上课记录 id，null 表示新增
 * @param onBack 返回上一页，保存成功后也走这个回调
 */
@Composable
fun LessonRecordFormScreen(
    onBack: () -> Unit,
    lessonId: Long? = null,
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    val isEdit = lessonId != null
    val context = LocalContext.current
    val studentList by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teacherList by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())

    // 编辑模式先读一次这条记录；新增模式不用等
    var origin by remember { mutableStateOf<LessonRecord?>(null) }
    var loaded by remember { mutableStateOf(!isEdit) }

    // 表单状态：新增给默认值（取设置页里的默认课时/默认科目），编辑在记录读回来后覆盖
    var selectedStudentId by remember { mutableLongStateOf(-1L) }
    var selectedTeacherId by remember { mutableLongStateOf(-1L) }
    var selectedSubject by remember {
        mutableStateOf(if (isEdit) null else AppPrefs.defaultSubject(context))
    }
    var lessonCountText by remember {
        mutableStateOf(
            if (isEdit) "" else formatLessonNumber(AppPrefs.defaultLessonCount(context))
        )
    }
    var lessonDateTs by remember { mutableLongStateOf(todayLocalDayStart()) }

    LaunchedEffect(lessonId) {
        if (lessonId != null) {
            val record = viewModel.getLessonById(lessonId).first()
            if (record != null) {
                origin = record
                selectedStudentId = record.studentId
                selectedTeacherId = record.teacherId
                selectedSubject = record.subject
                lessonCountText = formatLessonNumber(record.lessonCount)
                lessonDateTs = record.lessonDate
            }
            loaded = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (isEdit) "编辑上课记录" else "新增上课记录",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (!loaded) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("加载中…")
            }
            return@Scaffold
        }

        // 编辑模式下记录被删掉了，给个明确提示，别让用户对着空表单保存
        if (isEdit && origin == null) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "这条上课记录已不存在",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        LessonRecordForm(
            studentList = studentList,
            teacherList = teacherList,
            selectedStudentId = selectedStudentId,
            selectedTeacherId = selectedTeacherId,
            selectedSubject = selectedSubject,
            lessonCountText = lessonCountText,
            lessonDateTs = lessonDateTs,
            onStudentSelected = { selectedStudentId = it.id },
            onTeacherSelected = { selectedTeacherId = it.id },
            onSubjectSelected = { selectedSubject = it },
            onLessonCountChange = { lessonCountText = it },
            onDateSelect = { lessonDateTs = it },
            onSubmit = { studentId, teacherId, subject, count, dateTs ->
                val old = origin
                if (old != null) {
                    // 编辑：保留 id，只改表单字段
                    viewModel.updateLesson(
                        old.copy(
                            studentId = studentId,
                            teacherId = teacherId,
                            subject = subject,
                            lessonCount = count,
                            lessonDate = dateTs
                        )
                    )
                } else {
                    viewModel.insertLesson(
                        LessonRecord(
                            studentId = studentId,
                            teacherId = teacherId,
                            subject = subject,
                            lessonCount = count,
                            lessonDate = dateTs
                        )
                    )
                }
                onBack()
            },
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
        )
    }
}

/**
 * 上课记录通用表单内容（表单页内部使用）
 * 校验状态放在表单内部：点击保存时计算并回写，输入变化时清除对应错误
 * @param studentList 学生列表
 * @param teacherList 教师列表
 * @param selectedStudentId 当前选中学生id
 * @param selectedTeacherId 当前选中教师id
 * @param selectedSubject 科目
 * @param lessonCountText 课时字符串
 * @param lessonDateTs 日期毫秒
 * @param onStudentSelected 选择学生回调
 * @param onTeacherSelected 选择教师回调
 * @param onSubjectSelected 选择科目回调
 * @param onLessonCountChange 课时文本变更
 * @param onDateSelect 选择日期回调
 * @param onSubmit 点击提交，返回校验通过后的数据：学生id，教师id，科目，课时Float，日期时间戳
 * @param modifier 修饰符
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonRecordForm(
    studentList: List<Student>,
    teacherList: List<Teacher>,
    selectedStudentId: Long,
    selectedTeacherId: Long,
    selectedSubject: String?,
    lessonCountText: String,
    lessonDateTs: Long,
    onStudentSelected: (Student) -> Unit,
    onTeacherSelected: (Teacher) -> Unit,
    onSubjectSelected: (String) -> Unit,
    onLessonCountChange: (String) -> Unit,
    onDateSelect: (Long) -> Unit,
    onSubmit: (studentId: Long, teacherId: Long, subject: String, lessonCount: Float, dateTs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    // 校验状态放表单内部，保证提交时真的会置位
    var errorStudent by remember { mutableStateOf(false) }
    var errorTeacher by remember { mutableStateOf(false) }
    var errorSubject by remember { mutableStateOf(false) }
    var errorLessonCount by remember { mutableStateOf(false) }

    val selectedStudent = studentList.firstOrNull { it.id == selectedStudentId }
    val selectedTeacher = teacherList.firstOrNull { it.id == selectedTeacherId }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            // DatePicker 按 UTC 算日期，本地零点要先换算成 UTC 零点
            initialSelectedDateMillis = localDayStartToUtcDayMillis(lessonDateTs)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onDateSelect(utcDayMillisToLocalDayStart(it))
                    }
                    showDatePicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 上课日期：只读输入框 + 透明覆盖层接管点击，与新增缴费页保持一致
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = formatMonthDay(lessonDateTs),
                onValueChange = {},
                readOnly = true,
                label = { Text("上课日期") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = "选择日期"
                    )
                }
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { showDatePicker = true }
            )
        }

        CommonDropdownSelect(
            items = studentList,
            selected = selectedStudent,
            displayText = { it.name },
            onItemSelect = {
                onStudentSelected(it)
                errorStudent = false
            },
            label = "学生*",
            isError = errorStudent,
            modifier = Modifier.fillMaxWidth()
        )

        CommonDropdownSelect(
            items = teacherList,
            selected = selectedTeacher,
            displayText = { it.name },
            onItemSelect = {
                onTeacherSelected(it)
                errorTeacher = false
            },
            label = "教师*",
            isError = errorTeacher,
            modifier = Modifier.fillMaxWidth()
        )

        SubjectSelect(
            mode = SubjectSelectMode.Single(
                selected = selectedSubject,
                onSelect = {
                    onSubjectSelected(it)
                    errorSubject = false
                }
            ),
            label = "科目*",
            isError = errorSubject,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = lessonCountText,
            onValueChange = { input ->
                // 课时过滤逻辑放在表单内部
                val filtered = buildString {
                    var dotCount = 0
                    for (c in input) {
                        when {
                            c.isDigit() -> append(c)
                            c == '.' && dotCount == 0 -> {
                                append(c)
                                dotCount++
                            }
                        }
                    }
                }
                onLessonCountChange(filtered)
                errorLessonCount = false
            },
            label = { Text("课时数*") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = errorLessonCount,
            supportingText = if (errorLessonCount) {
                { Text("请输入大于 0 的课时数") }
            } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        Button(
            onClick = {
                // 校验结果必须写回 state，否则 isError 永远不会亮
                val countFloat = lessonCountText.toFloatOrNull()
                val errStu = selectedStudentId <= 0
                val errTea = selectedTeacherId <= 0
                val errSub = selectedSubject.isNullOrBlank()
                val errCount = countFloat == null || countFloat <= 0f

                errorStudent = errStu
                errorTeacher = errTea
                errorSubject = errSub
                errorLessonCount = errCount

                if (!errStu && !errTea && !errSub && !errCount) {
                    onSubmit(
                        selectedStudentId,
                        selectedTeacherId,
                        selectedSubject!!,
                        countFloat!!,
                        lessonDateTs
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("保存")
        }
    }
}