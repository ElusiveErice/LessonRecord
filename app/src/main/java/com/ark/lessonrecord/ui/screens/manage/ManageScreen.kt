package com.ark.lessonrecord.ui.screens.manage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults.buttonColors
import androidx.compose.material3.ButtonDefaults.elevatedButtonColors
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.db.Student
import com.ark.lessonrecord.db.Teacher
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.ui.theme.StudentTheme
import com.ark.lessonrecord.ui.theme.TeacherTheme

@Composable
fun ManageScreen(
    navController: NavHostController,
    vm: ManageViewModel = getManageVm()
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("学生管理", "教师管理")

    val studentList by vm.uiStudentList.collectAsState()
    val teacherList by vm.uiTeacherList.collectAsState()

    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showAddTeacherDialog by remember { mutableStateOf(false) }

    var showDeleteStudentDialog by remember { mutableStateOf(false) }
    var deletingStudent: Student? by remember { mutableStateOf(null) }

    var showDeleteTeacherDialog by remember { mutableStateOf(false) }
    var deletingTeacher: Teacher? by remember { mutableStateOf(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Tab导航：保留全局主题，不套局部业务主题
            Row(modifier = Modifier.fillMaxWidth()) {
                tabTitles.forEachIndexed { index, title ->
                    val selected = tabIndex == index
                    Button(
                        onClick = { tabIndex = index },
                        modifier = Modifier.weight(1f),
                        colors = if (selected) {
                            buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            elevatedButtonColors()
                        }
                    ) {
                        Text(title)
                    }
                }
            }

            when (tabIndex) {
                0 -> {
                    StudentTheme {
                        if (studentList.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "暂无学生，点击右下角新增",
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                items(
                                    count = studentList.size,
                                    key = { index -> studentList[index].student.id }
                                ) { index ->
                                    val item = studentList[index]
                                    StudentItem(
                                        student = item.student,
                                        remainLessonCount = item.remainLessonCount,
                                        onClick = {},
                                        onDeleteClick = {
                                            deletingStudent = item.student
                                            showDeleteStudentDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    TeacherTheme {
                        if (teacherList.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = "暂无教师，点击右下角新增",
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                items(
                                    count = teacherList.size,
                                    key = { index -> teacherList[index].teacher.id }
                                ) { index ->
                                    val item = teacherList[index]
                                    TeacherItem(
                                        teacher = item.teacher,
                                        totalLessonCount = item.totalLessonCount,
                                        onClick = {},
                                        onDeleteClick = {
                                            deletingTeacher = item.teacher
                                            showDeleteTeacherDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // FAB悬浮按钮：全局导航控件，保持全局主题
        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            onClick = {
                if (tabIndex == 0) {
                    showAddStudentDialog = true
                } else {
                    showAddTeacherDialog = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ) {
            Icon(Icons.Filled.Add, contentDescription = "新增")
        }
    }

    if (showAddStudentDialog) {
        AddStudentDialog(
            onDismiss = { showAddStudentDialog = false },
            onConfirm = { name, gender, school, contact ->
                vm.addStudent(
                    Student(
                        name = name,
                        gender = gender,
                        school = school,
                        contact = contact,
                        isDeleted = false
                    )
                )
                showAddStudentDialog = false
            }
        )
    }

    if (showAddTeacherDialog) {
        AddTeacherDialog(
            onDismiss = { showAddTeacherDialog = false },
            onConfirm = { name, gender, subject, contact ->
                vm.addTeacher(
                    Teacher(
                        name = name,
                        gender = gender,
                        subject = subject,
                        contact = contact,
                        isDeleted = false
                    )
                )
                showAddTeacherDialog = false
            }
        )
    }

    if (showDeleteStudentDialog && deletingStudent != null) {
        AlertDialog(
            onDismissRequest = { showDeleteStudentDialog = false },
            title = { Text("确认删除") },
            text = { Text("确定要软删除学生【${deletingStudent!!.name}】吗？") },
            confirmButton = {
                Button(onClick = {
                    vm.softDeleteStudent(deletingStudent!!.id)
                    showDeleteStudentDialog = false
                }) {
                    Text("删除")
                }
            },
            dismissButton = {
                Button(onClick = { showDeleteStudentDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showDeleteTeacherDialog && deletingTeacher != null) {
        AlertDialog(
            onDismissRequest = { showDeleteTeacherDialog = false },
            title = { Text("确认删除") },
            text = { Text("确定要软删除教师【${deletingTeacher!!.name}】吗？") },
            confirmButton = {
                Button(onClick = {
                    vm.softDeleteTeacher(deletingTeacher!!.id)
                    showDeleteTeacherDialog = false
                }) {
                    Text("删除")
                }
            },
            dismissButton = {
                Button(onClick = { showDeleteTeacherDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
fun getManageVm(): ManageViewModel {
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
            return ManageViewModel(repo) as T
        }
    })
}