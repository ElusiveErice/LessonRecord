package com.ark.lessonrecord.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room数据库主类
 * 改表结构时：实体改了就把 version +1，并在 Migrations.kt 里补一个对应的 Migration
 */
@Database(
    entities = [Student::class, Teacher::class, LessonRecord::class, PaymentRecord::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun teacherDao(): TeacherDao
    abstract fun lessonRecordDao(): LessonRecordDao
    abstract fun paymentRecordDao(): PaymentRecordDao
    abstract fun maintenanceDao(): MaintenanceDao

    companion object {
        /**
         * 单例实例
         */
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * 获取数据库单例
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
                instance
            }
        }

        /**
         * 关掉并丢弃单例，恢复备份替换数据库文件后需要重新打开
         */
        fun closeInstance() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }

        /** 数据库文件名，备份/恢复要用 */
        const val DB_NAME = "lesson_db"

        /** 当前结构版本，恢复备份时用来判断备份是否来自更新的版本 */
        const val CURRENT_VERSION = 2
    }
}