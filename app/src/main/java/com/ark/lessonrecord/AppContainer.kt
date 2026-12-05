package com.ark.lessonrecord

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.ark.lessonrecord.db.AppDatabase
import com.ark.lessonrecord.repository.LessonRepository
import com.ark.lessonrecord.utils.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 应用级依赖容器：数据库与仓库在这里装配一次，全局复用。
 * 之前每个页面各写一遍「getInstance + new Repository」，六处重复，改起来容易漏。
 */
class AppContainer(context: Context) {

    /** 应用上下文，导出等需要写文件的场景直接用 */
    val appContext: Context = context.applicationContext

    @Volatile
    private var dbInstance: AppDatabase? = null

    @Volatile
    private var repoInstance: LessonRepository? = null

    /** 数据库单例 */
    val database: AppDatabase
        get() = dbInstance ?: synchronized(this) {
            dbInstance ?: AppDatabase.getInstance(appContext).also { dbInstance = it }
        }

    /** 仓库单例，所有 ViewModel 共用 */
    val repository: LessonRepository
        get() = repoInstance ?: synchronized(this) {
            repoInstance ?: run {
                val db = database
                LessonRepository(
                    studentDao = db.studentDao(),
                    teacherDao = db.teacherDao(),
                    lessonRecordDao = db.lessonRecordDao(),
                    paymentRecordDao = db.paymentRecordDao(),
                    maintenanceDao = db.maintenanceDao()
                ).also { repoInstance = it }
            }
        }

    /**
     * 深色模式：根节点要跟着这个值切换主题，
     * 放这里是为了让设置页改了之后整个 Activity 立刻重绘
     */
    private val _darkMode = MutableStateFlow(AppPrefs.darkMode(appContext))
    val darkMode: StateFlow<Int> = _darkMode.asStateFlow()

    /** 切换深色模式（跟随系统 / 始终深色），同时落盘 */
    fun setDarkMode(mode: Int) {
        AppPrefs.setDarkMode(appContext, mode)
        _darkMode.value = mode
    }

    /**
     * 恢复备份时调用：先关库，再丢弃缓存的库和仓库，下次访问会重新打开文件
     */
    fun resetDatabase() {
        synchronized(this) {
            runCatching { dbInstance?.close() }
            dbInstance = null
            repoInstance = null
        }
        AppDatabase.closeInstance()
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