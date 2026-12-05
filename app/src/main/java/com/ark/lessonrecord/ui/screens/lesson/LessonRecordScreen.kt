package com.ark.lessonrecord.ui.screens.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.LessonRecord
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.CommonDropdownSelect
import com.ark.lessonrecord.ui.components.SubjectSelect
import com.ark.lessonrecord.ui.components.SubjectSelectMode
import com.ark.lessonrecord.utils.formatMonthDay
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLessonRecordScreen(
    lessonRecordId: Long,
    onBack: () -> Unit,
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    var targetRecord: LessonRecord? by remember { mutableStateOf(null) }
    val studentList by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teacherList by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())

    // 根据id加载数据
    LaunchedEffect(lessonRecordId) {
        viewModel.getLessonById(lessonRecordId).collectLatest {
            targetRecord = it
        }
    }
    // 等待数据加载
    val record = targetRecord
    if (record == null) {
        // 加载中
        return
    }

    // 表单状态，回显原始数据
    var selectedStudentId by remember { mutableLongStateOf(record.studentId) }
    var selectedTeacherId by remember { mutableLongStateOf(record.teacherId) }
    var selectedSubject by remember { mutableStateOf(record.subject) }
    var lessonCountText by remember { mutableStateOf(record.lessonCount.toString()) }
    var lessonDateTs by remember { mutableLongStateOf(record.lessonDate) }

    var errorStudent by remember { mutableStateOf(false) }
    var errorTeacher by remember { mutableStateOf(false) }
    var errorSubject by remember { mutableStateOf(false) }
    var errorLessonCount by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("编辑上课记录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        LessonRecordForm(
            studentList = studentList,
            teacherList = teacherList,
            selectedStudentId = selectedStudentId,
            selectedTeacherId = selectedTeacherId,
            selectedSubject = selectedSubject,
            lessonCountText = lessonCountText,
            lessonDateTs = lessonDateTs,
            errorStudent = errorStudent,
            errorTeacher = errorTeacher,
            errorSubject = errorSubject,
            errorLessonCount = errorLessonCount,
            onStudentSelected = {
                selectedStudentId = it.id
                errorStudent = false
            },
            onTeacherSelected = {
                selectedTeacherId = it.id
                errorTeacher = false
            },
            onSubjectSelected = {
                selectedSubject = it
                errorSubject = false
            },
            onLessonCountChange = {
                lessonCountText = it
                errorLessonCount = false
            },
            onDateSelect = {
                lessonDateTs = it
            },
            onSubmit = { selectedStudentId, selectedTeacherId, subject, count, dateTs ->
                val updated = record.copy(
                    studentId = selectedStudentId,
                    teacherId = selectedTeacherId,
                    subject = subject,
                    lessonCount = count,
                    lessonDate = dateTs
                )
                viewModel.updateLesson(updated)
                onBack()
            },
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLessonRecordScreen(
    onBack: () -> Unit,
    viewModel: LessonRecordViewModel = getLessonRecordVm()
) {
    val studentList by viewModel.activeStudentsFlow.collectAsState(initial = emptyList())
    val teacherList by viewModel.activeTeachersFlow.collectAsState(initial = emptyList())

    var selectedStudentId by remember { mutableLongStateOf(-1L) }
    var selectedTeacherId by remember { mutableLongStateOf(-1L) }
    var selectedSubject by remember { mutableStateOf("") }
    var lessonCountText by remember { mutableStateOf("1") }
    var lessonDateTs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var errorStudent by remember { mutableStateOf(false) }
    var errorTeacher by remember { mutableStateOf(false) }
    var errorSubject by remember { mutableStateOf(false) }
    var errorLessonCount by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("新增上课记录") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        LessonRecordForm(
            studentList = studentList,
            teacherList = teacherList,
            selectedStudentId = selectedStudentId,
            selectedTeacherId = selectedTeacherId,
            selectedSubject = selectedSubject,
            lessonCountText = lessonCountText,
            lessonDateTs = lessonDateTs,
            errorStudent = errorStudent,
            errorTeacher = errorTeacher,
            errorSubject = errorSubject,
            errorLessonCount = errorLessonCount,
            onStudentSelected = {
                selectedStudentId = it.id
                errorStudent = false
            },
            onTeacherSelected = {
                selectedTeacherId = it.id
                errorTeacher = false
            },
            onSubjectSelected = {
                selectedSubject = it
                errorSubject = false
            },
            onLessonCountChange = {
                lessonCountText = it
                errorLessonCount = false
            },
            onDateSelect = {
                lessonDateTs = it
            },
            onSubmit = { selectedStudentId, selectedTeacherId, subject, count, dateTs ->
                val record = LessonRecord(
                    studentId = selectedStudentId,
                    teacherId = selectedTeacherId,
                    subject = subject,
                    lessonCount = count,
                    lessonDate = dateTs
                )
                viewModel.insertLesson(record)
                onBack()
            },
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
        )
    }
}


/**
 * 上课记录通用表单，新增、编辑共用
 * @param studentList 学生列表
 * @param teacherList 教师列表
 * @param selectedStudentId 当前选中学生id
 * @param selectedTeacherId 当前选中教师id
 * @param selectedSubject 科目
 * @param lessonCountText 课时字符串
 * @param lessonDateTs 日期毫秒
 * @param errorStudent 学生错误标记
 * @param errorTeacher 教师错误标记
 * @param errorSubject 科目错误标记
 * @param errorLessonCount 课时错误标记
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
fun LessonRecordForm(
    studentList: List<Student>,
    teacherList: List<Teacher>,
    selectedStudentId: Long,
    selectedTeacherId: Long,
    selectedSubject: String?,
    lessonCountText: String,
    lessonDateTs: Long,
    errorStudent: Boolean,
    errorTeacher: Boolean,
    errorSubject: Boolean,
    errorLessonCount: Boolean,
    onStudentSelected: (Student) -> Unit,
    onTeacherSelected: (Teacher) -> Unit,
    onSubjectSelected: (String) -> Unit,
    onLessonCountChange: (String) -> Unit,
    onDateSelect: (Long) -> Unit,
    onSubmit: (studentId: Long, teacherId: Long, subject: String, lessonCount: Float, dateTs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedStudent = studentList.firstOrNull { it.id == selectedStudentId }
    val selectedTeacher = teacherList.firstOrNull { it.id == selectedTeacherId }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = lessonDateTs,
        selectableDates = object : SelectableDates {}
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onDateSelect(it)
                    }
                    showDatePicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                Button(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState, showModeToggle = false, title = {})
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = false,
            onExpandedChange = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = formatMonthDay(lessonDateTs),
                onValueChange = {},
                readOnly = true,
                label = { Text("上课日期") },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = false) }
            )
        }

        CommonDropdownSelect(
            items = studentList,
            selected = selectedStudent,
            displayText = { it.name },
            onItemSelect = onStudentSelected,
            label = "学生*",
            isError = errorStudent,
            modifier = Modifier.fillMaxWidth()
        )

        CommonDropdownSelect(
            items = teacherList,
            selected = selectedTeacher,
            displayText = { it.name },
            onItemSelect = onTeacherSelected,
            label = "教师*",
            isError = errorTeacher,
            modifier = Modifier.fillMaxWidth()
        )

        SubjectSelect(
            mode = SubjectSelectMode.Single(
                selected = selectedSubject,
                onSelect = onSubjectSelected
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
            },
            label = { Text("课时数*") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = errorLessonCount,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        Button(
            onClick = {
                // 表单内部做校验
                val errStu = selectedStudentId <= 0
                val errTea = selectedTeacherId <= 0
                val errSub = selectedSubject.isNullOrBlank()
                val countFloat = lessonCountText.toFloatOrNull()
                val errCount = countFloat == null || countFloat <= 0f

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