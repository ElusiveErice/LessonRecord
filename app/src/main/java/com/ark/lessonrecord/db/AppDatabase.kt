package com.ark.lessonrecord.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room数据库主类
 */
@Database(
    entities = [Student::class, Teacher::class, LessonRecord::class, PaymentRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun teacherDao(): TeacherDao
    abstract fun lessonRecordDao(): LessonRecordDao
    abstract fun paymentRecordDao(): PaymentRecordDao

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
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lesson_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}