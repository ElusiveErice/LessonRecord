package com.ark.lessonrecord

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.pages.StudentListPage
import com.ark.lessonrecord.repository.LessonRepository

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. 获取数据库实例
        val db = AppDatabase.getInstance(this)
        // 2. 组装 Repository，把所有Dao传进去
        val repository = LessonRepository(
            studentDao = db.studentDao(),
            teacherDao = db.teacherDao(),
            lessonRecordDao = db.lessonRecordDao(),
            paymentRecordDao = db.paymentRecordDao()
        )

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // 学生列表页面
                    StudentListPage(
                        repository = repository,
                        onStudentClick = { student ->
                            // 👉 以后在这里跳转学生详情页，现在先打印日志
                            println("点击学生：${student.name}，id=${student.id}")
                        }
                    )
                }
            }
        }
    }
}