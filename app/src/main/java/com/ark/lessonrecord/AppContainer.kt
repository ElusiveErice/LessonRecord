package com.ark.lessonrecord

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.repository.LessonRepository

/**
 * 应用级依赖容器：数据库与仓库在这里装配一次，全局复用。
 * 之前每个页面各写一遍「getInstance + new Repository」，六处重复，改起来容易漏。
 */
class AppContainer(context: Context) {

    /** 应用上下文，导出等需要写文件的场景直接用 */
    val appContext: Context = context.applicationContext

    /** 数据库单例 */
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    /** 仓库单例，所有 ViewModel 共用 */
    val repository: LessonRepository by lazy {
        val db = database
        LessonRepository(
            studentDao = db.studentDao(),
            teacherDao = db.teacherDao(),
            lessonRecordDao = db.lessonRecordDao(),
            paymentRecordDao = db.paymentRecordDao()
        )
    }
}

/**
 * Application 持有唯一容器，页面通过 rememberAppContainer() 取用
 */
class LessonApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

/**
 * 取应用级容器。Preview 等没有自定义 Application 的场景退化为临时容器，保证不崩
 */
@Composable
fun rememberAppContainer(): AppContainer {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        (context as? LessonApp)?.container ?: AppContainer(context)
    }
}