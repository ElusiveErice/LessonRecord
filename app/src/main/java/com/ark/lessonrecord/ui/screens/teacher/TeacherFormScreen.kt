package com.ark.lessonrecord.ui.screens.teacher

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
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.ui.components.AppTopBar
import com.ark.lessonrecord.ui.components.CommonDropdownSelect
import com.ark.lessonrecord.ui.components.FormErrorTip
import com.ark.lessonrecord.ui.components.SubjectSelect
import com.ark.lessonrecord.ui.components.SubjectSelectMode
import com.ark.lessonrecord.ui.components.genderOptionList

/**
 * 教师表单页：新增与编辑共用
 * 传 teacherId 为编辑（先读库里现有资料预填），不传为新增
 * @param teacherId 要编辑的教师 id，null 表示新增
 * @param onBack 返回上一页，保存成功后也走这个回调
 */
@Composable
fun TeacherFormScreen(
    onBack: () -> Unit,
    teacherId: Long? = null,
    vm: TeacherViewModel = getTeacherVm()
) {
    val isEdit = teacherId != null

    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf<String?>(null) }
    var selectedSubjects by remember { mutableStateOf(emptyList<String>()) }
    var contact by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf(false) }
    var genderError by remember { mutableStateOf(false) }
    var subjectError by remember { mutableStateOf(false) }

    var origin by remember { mutableStateOf<Teacher?>(null) }
    var loaded by remember { mutableStateOf(!isEdit) }

    LaunchedEffect(teacherId) {
        if (teacherId != null) {
            val teacher = vm.findTeacher(teacherId)
            if (teacher != null) {
                origin = teacher
                name = teacher.name
                gender = teacher.gender
                // 库里科目是用逗号拼起来的字符串
                selectedSubjects = teacher.subject.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                contact = teacher.contact.orEmpty()
            }
            loaded = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = if (isEdit) "编辑教师" else "新增教师",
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
                    { Text("请输入教师姓名") }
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

            // 授课科目：复用多选科目组件，下拉里勾选，支持多门
            SubjectSelect(
                mode = SubjectSelectMode.Multi(
                    selectedList = selectedSubjects,
                    onSelectChange = {
                        selectedSubjects = it
                        subjectError = false
                    }
                ),
                label = "授课科目*（可多选）",
                modifier = Modifier.fillMaxWidth(),
                isError = subjectError
            )
            if (subjectError) {
                FormErrorTip(text = "至少选择一门科目")
            }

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
                    subjectError = selectedSubjects.isEmpty()

                    if (!nameError && genderValue != null && !subjectError) {
                        val subjectValue = selectedSubjects.joinToString(",")
                        val current = origin
                        if (current != null) {
                            vm.updateTeacher(
                                current.copy(
                                    name = nameTrim,
                                    gender = genderValue,
                                    subject = subjectValue,
                                    contact = contact.trim().ifBlank { null }
                                )
                            )
                        } else {
                            vm.addTeacher(
                                Teacher(
                                    name = nameTrim,
                                    gender = genderValue,
                                    subject = subjectValue,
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