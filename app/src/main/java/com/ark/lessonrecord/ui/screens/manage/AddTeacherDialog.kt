package com.ark.lessonrecord.ui.screens.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ark.lessonrecord.ui.components.GenderRadioGroup
import com.ark.lessonrecord.ui.theme.TeacherTheme

private val subjectList =
    listOf("语文", "数学", "英语", "物理", "化学", "生物", "政治", "历史", "地理")

@Composable
fun AddTeacherDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var selectedSubjects by remember { mutableStateOf(emptySet<String>()) }
    var contact by remember { mutableStateOf("") }

    var nameError by remember { mutableStateOf(false) }
    var genderError by remember { mutableStateOf(false) }
    var subjectError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            TeacherTheme {
                Text(
                    text = "新增教师",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                )

                GenderRadioGroup(
                    selectedGender = gender,
                    onGenderChange = {
                        gender = it
                        genderError = false
                    },
                    isError = genderError
                )

                Column {
                    Text("授课科目*（可多选）", style = MaterialTheme.typography.bodyMedium)
                    Column {
                        subjectList.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
                            ) {
                                rowItems.forEach { sub ->
                                    Row {
                                        Checkbox(
                                            checked = selectedSubjects.contains(sub),
                                            onCheckedChange = { checked ->
                                                subjectError = false
                                                selectedSubjects =
                                                    if (checked) selectedSubjects + sub else selectedSubjects - sub
                                            }
                                        )
                                        Text(sub)
                                    }
                                }
                            }
                        }
                    }
                    if (subjectError) {
                        Text(
                            text = "至少选择一门科目",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("联系方式(选填)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TeacherTheme {
                Button(
                    onClick = {
                        val nameTrim = name.trim()
                        val genderTrim = gender.trim()
                        nameError = nameTrim.isBlank()
                        genderError = genderTrim.isBlank()
                        subjectError = selectedSubjects.isEmpty()

                        if (!nameError && !genderError && !subjectError) {
                            val subjectStr = selectedSubjects.joinToString(",")
                            onConfirm(
                                nameTrim,
                                genderTrim,
                                subjectStr,
                                contact.trim().ifBlank { null })
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Text("保存")
                }
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}