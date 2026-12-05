package com.ark.lessonrecord.ui.screens.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.CommonDropdownSelect
import com.ark.lessonrecord.ui.components.FormErrorTip
import com.ark.lessonrecord.ui.components.genderOptionList

/**
 * 学生表单页：新增与编辑共用
 * 传 studentId 为编辑（先读库里现有资料预填），不传为新增
 * @param studentId 要编辑的学生 id，null 表示新增
 * @param onBack 返回上一页，保存成功后也走这个回调
 */
@Composable
fun StudentFormScreen(
    onBack: () -> Unit,
    studentId: Long? = null,
    vm: StudentViewModel = getStudentVm()
) {
    val isEdit = studentId != null

    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf<String?>(null) }
    var school by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf(false) }
    var genderError by remember { mutableStateOf(false) }

    // 编辑模式先读一次库里数据做预填；新增模式不用等
    var origin by remember { mutableStateOf<Student?>(null) }
    var loaded by remember { mutableStateOf(!isEdit) }

    LaunchedEffect(studentId) {
        if (studentId != null) {
            val student = vm.findStudent(studentId)
            if (student != null) {
                origin = student
                name = student.name
                gender = student.gender
                school = student.school.orEmpty()
                contact = student.contact.orEmpty()
            }
            loaded = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (isEdit) "编辑学生" else "新增学生",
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

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = false
                },
                label = { Text("姓名*") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("请输入学生姓名") }
                } else null
            )

            // 性别：下拉框，外观与其他输入框保持一致
            CommonDropdownSelect(
                items = genderOptionList,
                selected = gender,
                displayText = { it },
                onItemSelect = {
                    gender = it
                    genderError = false
                },
                label = "性别*",
                isError = genderError,
                modifier = Modifier.fillMaxWidth()
            )
            if (genderError) {
                FormErrorTip(text = "请选择性别")
            }

            OutlinedTextField(
                value = school,
                onValueChange = { school = it },
                label = { Text("学校(选填)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("联系方式(选填)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = {
                    val nameTrim = name.trim()
                    val genderValue = gender
                    nameError = nameTrim.isBlank()
                    genderError = genderValue == null
                    if (!nameError && genderValue != null) {
                        val current = origin
                        if (current != null) {
                            // 编辑：保留 id 与软删除标记，只改表单字段
                            vm.updateStudent(
                                current.copy(
                                    name = nameTrim,
                                    gender = genderValue,
                                    school = school.trim().ifBlank { null },
                                    contact = contact.trim().ifBlank { null }
                                )
                            )
                        } else {
                            vm.addStudent(
                                Student(
                                    name = nameTrim,
                                    gender = genderValue,
                                    school = school.trim().ifBlank { null },
                                    contact = contact.trim().ifBlank { null },
                                    isDeleted = false
                                )
                            )
                        }
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存")
            }
        }
    }
}